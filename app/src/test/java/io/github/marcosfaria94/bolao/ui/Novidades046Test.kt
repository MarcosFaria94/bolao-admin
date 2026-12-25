package io.github.marcosfaria94.bolao.ui

import io.github.marcosfaria94.bolao.data.Parametros
import io.github.marcosfaria94.bolao.domain.Efetivacao
import io.github.marcosfaria94.bolao.domain.Modalidade
import io.github.marcosfaria94.bolao.domain.indices.AuditoriaRegras
import io.github.marcosfaria94.bolao.domain.indices.IndiceEspecial
import io.github.marcosfaria94.bolao.domain.indices.IndiceK
import io.github.marcosfaria94.bolao.domain.indices.ParametrosK
import io.github.marcosfaria94.bolao.domain.indices.RegistroK
import io.github.marcosfaria94.bolao.ui.ajustes.AjudaDosParametros
import io.github.marcosfaria94.bolao.ui.ajustes.SecaoAjuste
import io.github.marcosfaria94.bolao.ui.ajustes.emOrdemDePreco
import io.github.marcosfaria94.bolao.ui.caixa.MARCAR_TODOS
import io.github.marcosfaria94.bolao.ui.caixa.ehPaginaDaCaixa
import io.github.marcosfaria94.bolao.ui.caixa.nomeDoCartao
import io.github.marcosfaria94.bolao.ui.caixa.textoDoConcurso
import io.github.marcosfaria94.bolao.ui.jogos.nomeDaModalidadeNasEstatisticas
import io.github.marcosfaria94.bolao.ui.jogos.opcoesDasEstatisticas
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.Instant
import java.time.LocalDate

/**
 * 0.46: os índices com a fatia de prêmios da MP 1.407 (de 43,79% para 41,68%, a partir do concurso certo de cada jogo), o cadeado
 * só do app, o botão e a janela do "Efetivar apostas", o preenchimento automático, o menu lateral dos Jogos (a calculadora e as
 * Estatísticas), o rascunho vencido que sai sempre e os preços em ordem.
 */
class Novidades046Test {

    private fun arquivo(vararg caminhos: String): File =
        caminhos.map { File(it) }.firstOrNull { it.exists() } ?: error("Arquivo não encontrado: ${caminhos.toList()}")

    private fun fonte(caminho: String) = arquivo("src/main/$caminho", "app/src/main/$caminho").readText()

    private val parametros = ParametrosK.ler(fonte("assets/parametros_k.json"))

    /** Os rateios pagos pela Caixa em volta da mudança, por jogo, em ordem de concurso. */
    private val rateios: Map<String, List<RegistroK>> =
        Json.parseToJsonElement(arquivo("src/test/resources/casos_mp1407.json", "app/src/test/resources/casos_mp1407.json").readText())
            .jsonObject["concursos"]!!.jsonArray
            .groupBy({ it.jsonObject["chave"]!!.jsonPrimitive.content }, { RegistroK.deJson(it.jsonObject["registro"]!!.jsonObject) })

    /** O último concurso de cada jogo com a fatia antiga (o seguinte já é da regra nova). */
    private val ultimoAntigo = mapOf(
        "megasena" to 3097, "lotofacil" to 3852, "quina" to 7184, "maismilionaria" to 416,
        "lotomania" to 3010, "duplasena" to 3043, "diadesorte" to 1370, "supersete" to 934,
    )

    @Test
    fun aFatiaDosPremiosDeCadaConcurso() {
        for ((chave, ultimo) in ultimoAntigo) {
            val m = parametros.modalidades.getValue(chave)
            assertEquals(chave, 0.4379, m.fracPremioNo(ultimo), 0.0)
            assertEquals(chave, 0.4168, m.fracPremioNo(ultimo + 1), 0.0)
            assertEquals(chave, 0.4168, m.fracPremio, 0.0)
        }
        // A Timemania é de outra regra (50%) e não mudou.
        val t = parametros.modalidades.getValue("timemania")
        assertEquals(0.5, t.fracPremio, 0.0)
        assertTrue(t.fracPremioAnteriores.isEmpty())
    }

    @Test
    fun osRateiosDeDezembroBatemNoCentavo() {
        val soComAntiga = parametros.copy(modalidades = parametros.modalidades.mapValues { (_, m) -> m.copy(fracPremio = m.fracPremioNo(1), fracPremioAnteriores = emptyList()) })
        var conferidos = 0
        var divergiam = 0
        for ((chave, lista) in rateios) {
            // Cada jogo tem o último concurso da regra antiga e pelo menos um da nova.
            ultimoAntigo[chave]?.let { n -> assertTrue(chave, lista.any { it.numero == n } && lista.any { it.numero > n }) }
            for (r in lista) {
                val anterior = lista.firstOrNull { it.numero == r.numero - 1 }
                // Sem o anterior, a Lotomania 3015 não tem o acumulado da faixa de 19 acertos (que veio do 3014).
                if (chave == "lotomania" && r.numero == 3015) continue
                val x = AuditoriaRegras.auditar(parametros, chave, r, anterior)
                assertNotNull("$chave ${r.numero}", x)
                assertTrue("$chave ${r.numero}: ${x!!.divergentes}", x.confere)
                conferidos++
                if (r.numero > (ultimoAntigo[chave] ?: Int.MAX_VALUE)) {
                    // Com a fatia antiga (os parâmetros da 1.5) o concurso novo não bate: era o aviso "Regras da Quina mudaram".
                    assertFalse("$chave ${r.numero}", AuditoriaRegras.auditar(soComAntiga, chave, r, anterior)!!.confere)
                    divergiam++
                }
            }
        }
        assertTrue("$conferidos conferidos, $divergiam da regra nova", conferidos >= 30 && divergiam >= 14)
    }

    @Test
    fun k1ComAFatiaNova() {
        // O mesmo concurso com a fatia antiga e com a nova: o k1 cai, no máximo, a parte dos prêmios que saiu (2,11 pontos).
        val antigos = parametros.copy(modalidades = parametros.modalidades.mapValues { (_, m) -> m.copy(fracPremio = m.fracPremioNo(1), fracPremioAnteriores = emptyList()) })
        for ((chave, u, a) in listOf(
            Triple("quina", 7183, 7182), Triple("lotofacil", 3853, 3852), Triple("diadesorte", 1371, 1370), Triple("lotomania", 3011, 3010),
            Triple("duplasena", 3044, 3043), Triple("supersete", 936, 935), Triple("maismilionaria", 418, 417), Triple("megasena", 3098, 3097),
        )) {
            val ru = rateios.getValue(chave).firstOrNull { it.numero == u } ?: continue
            val ra = rateios.getValue(chave).firstOrNull { it.numero == a } ?: continue
            val antes = IndiceK.calcular(antigos, chave, ru, ra).k1 ?: continue
            val agora = IndiceK.calcular(parametros, chave, ru, ra).k1!!
            println("k1 $chave ${ru.numero + 1}: ${"%.4f".format(antes)} -> ${"%.4f".format(agora)}")
            if (ru.numero + 1 > ultimoAntigo.getValue(chave)) assertTrue("$chave $antes $agora", agora < antes && antes - agora < 0.0212)
            else assertEquals(antes, agora, 1e-12)
        }
    }

    @Test
    fun especiaisNaRegraDeAgora() {
        val m = parametros.modalidades.getValue("lotofacil")
        // Um especial da Lotofácil de antes da mudança, com prêmios fixos e de rateio.
        val r = RegistroK(
            numero = 3400, valorArrecadado = 100_000_000.0, indicadorConcursoEspecial = 2,
            ganhadores = mapOf(1 to 10, 2 to 1000, 3 to 100_000, 4 to 500_000, 5 to 1_000_000),
            premios = mapOf(1 to 2_000_000.0, 2 to 2_000.0, 3 to 35.0, 4 to 14.0, 5 to 7.0),
        )
        val (k1, k2) = IndiceEspecial.retorno(m, parametros.k2PMinimo, r)!!
        val (n1, n2) = IndiceEspecial.naRegraDeAgora(m, parametros.k2PMinimo, parametros.irAliquota, r, k1, k2)
        assertEquals(k1 - 0.0211 * 0.7, n1, 1e-9)
        // O k2 dela é só de prêmios fixos: não muda.
        assertEquals(k2, n2, 1e-12)
        // Um especial já da regra nova fica como está.
        assertEquals(k1 to k2, IndiceEspecial.naRegraDeAgora(m, parametros.k2PMinimo, parametros.irAliquota, r.copy(numero = 3900), k1, k2))
    }

    @Test
    fun oCadeadoESoDoApp() {
        // Nada é desenhado dentro da página do site (era de lá que o cadeado sumia e mudava de tamanho).
        val pagina = fonte("assets/caixa/pagina.js")
        assertFalse(pagina.contains("createElement") || pagina.contains("bolao-cadeado"))
        val tela = fonte("java/io/github/marcosfaria94/bolao/ui/caixa/CaixaTela.kt")
        assertTrue(tela.contains("val TAMANHO_DO_CADEADO = 44.dp"))
        assertFalse(tela.contains("PosicaoDoCookie") || tela.contains("naPagina"))
        assertTrue(tela.contains("BotaoDoCadeado(navegador)") && tela.contains("BotaoDeEfetivar(navegador, navegador.pendentes)"))
    }

    @Test
    fun preenchimentoSoNasPaginasDaCaixa() {
        assertTrue(ehPaginaDaCaixa("https://login.caixa.gov.br/auth/realms/internet/login-actions/authenticate?x=1"))
        assertTrue(ehPaginaDaCaixa("https://www.loteriasonline.caixa.gov.br/silce-web/#/home"))
        for (fora in listOf(null, "", "http://login.caixa.gov.br/", "https://caixa.gov.br.golpe.com/", "https://logincaixa.gov.br/", "https://golpe.com/?u=https://login.caixa.gov.br", "https://login.caixa.gov.br@golpe.com/", "javascript:alert(1)")) {
            assertFalse("$fora", ehPaginaDaCaixa(fora))
        }
        val js = fonte("assets/caixa/preencher.js")
        assertTrue(js.contains("caixa\\.gov\\.br$") && js.contains("'recusado'"))
        // Fica nos Ajustes (para mudar ou apagar) e, enquanto não está configurado, no menu da Loteria.
        assertEquals("Login da Caixa", SecaoAjuste.PREENCHIMENTO.titulo(false))
        assertFalse(SecaoAjuste.PREENCHIMENTO.temTela)
    }

    @Test
    fun janelaDeEfetivar() {
        assertEquals("Todos", MARCAR_TODOS)
        val g = Efetivacao.Grupo(Modalidade.QUINA, 7196, false, LocalDate.of(2026, 12, 27), emptyList())
        assertEquals("Marcar Quina, concurso 7196", nomeDoCartao(g))
        assertEquals("Concurso 7196 · Dom 27/12", textoDoConcurso(g))
        assertEquals("Concurso 3100 (especial)", textoDoConcurso(g.copy(modalidade = Modalidade.MEGA_SENA, concurso = 3100, especial = true, sorteio = null)))
    }

    @Test
    fun menuDosJogos() {
        // As Estatísticas começam pela modalidade: todas menos a Federal e, até o sorteio, a Mega da Virada à parte.
        val antes = opcoesDasEstatisticas(Instant.parse("2026-12-25T12:00:00Z"))
        assertEquals(Modalidade.ATIVAS.filter { it != Modalidade.FEDERAL }, antes.filter { it.especial == null }.map { it.modalidade })
        assertEquals("Estatísticas da Mega da Virada", nomeDaModalidadeNasEstatisticas(antes.last()))
        assertEquals("Estatísticas da Quina", nomeDaModalidadeNasEstatisticas(antes.first { it.modalidade == Modalidade.QUINA }))
        assertTrue(opcoesDasEstatisticas(Instant.parse("2027-01-02T12:00:00Z")).none { it.especial != null })
        // A barra de cima sem a calculadora e sem o recarregar; os Detalhes sem o ícone das Estatísticas.
        val raiz = fonte("java/io/github/marcosfaria94/bolao/ui/AppRaiz.kt")
        assertFalse(raiz.contains("BotaoDaCalculadora") || raiz.contains("Icons.Outlined.Refresh"))
        assertFalse(fonte("java/io/github/marcosfaria94/bolao/ui/jogos/ModalidadeTela.kt").contains("Icons.Outlined.Insights"))
    }

    @Test
    fun parametrosERascunhos() {
        assertTrue(Parametros().permitirRascunhos)
        assertTrue(AjudaDosParametros.PERMITIR_RASCUNHOS.contains("Quando o concurso do rascunho é sorteado, ele é excluído sozinho."))
        assertFalse(fonte("java/io/github/marcosfaria94/bolao/ui/ajustes/AjustesParametros.kt").contains("Excluir rascunho quando o concurso vira"))
    }

    @Test
    fun precosEmOrdem() {
        val ordem = emOrdemDePreco { it.precoPadrao }
        assertEquals(Modalidade.ATIVAS.filter { !it.precoVariavel }.toSet(), ordem.toSet())
        assertEquals(ordem.map { it.precoPadrao }.sorted(), ordem.map { it.precoPadrao })
        println("preços: " + ordem.joinToString { "${it.nome} ${it.precoPadrao}" })
        // Um preço mudado nos Ajustes muda o lugar.
        assertEquals(Modalidade.QUINA, emOrdemDePreco { if (it == Modalidade.QUINA) 1L else it.precoPadrao }.first())
    }
}
