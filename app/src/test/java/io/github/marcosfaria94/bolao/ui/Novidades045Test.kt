package io.github.marcosfaria94.bolao.ui

import io.github.marcosfaria94.bolao.data.Aposta
import io.github.marcosfaria94.bolao.data.Estado
import io.github.marcosfaria94.bolao.data.Operacoes
import io.github.marcosfaria94.bolao.data.Parametros
import io.github.marcosfaria94.bolao.data.Pendencias
import io.github.marcosfaria94.bolao.domain.Especiais
import io.github.marcosfaria94.bolao.domain.Modalidade
import io.github.marcosfaria94.bolao.ui.aposta.AVISO_SEM_RASCUNHOS
import io.github.marcosfaria94.bolao.ui.aposta.Saida
import io.github.marcosfaria94.bolao.ui.aposta.saidaDaTela
import io.github.marcosfaria94.bolao.ui.caixa.ESCALA_DO_CADEADO
import io.github.marcosfaria94.bolao.ui.caixa.FimDoLote
import io.github.marcosfaria94.bolao.ui.caixa.textoDasFechadas
import io.github.marcosfaria94.bolao.ui.caixa.textoDoFimDoLote
import io.github.marcosfaria94.bolao.ui.caixa.OCIOSIDADE_MS
import io.github.marcosfaria94.bolao.ui.caixa.ROTA_MENU_EFETIVAR
import io.github.marcosfaria94.bolao.ui.caixa.mensagemDoPreenchimento
import io.github.marcosfaria94.bolao.ui.caixa.numerosDoCpf
import io.github.marcosfaria94.bolao.ui.painel.TipoDoResumo
import io.github.marcosfaria94.bolao.ui.painel.avisoDaExclusaoDeRascunhos
import io.github.marcosfaria94.bolao.ui.painel.contadorDeApostas
import io.github.marcosfaria94.bolao.ui.painel.contadorDeJogos
import io.github.marcosfaria94.bolao.ui.painel.rascunhosDoFiltro
import io.github.marcosfaria94.bolao.ui.painel.resumoDasPendencias
import io.github.marcosfaria94.bolao.ui.painel.rotaDosRascunhos
import io.github.marcosfaria94.bolao.ui.painel.tituloDaExclusaoDeRascunhos
import io.github.marcosfaria94.bolao.ui.painel.tituloDoAtalhoDosRascunhos
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

/**
 * 0.45: o nome do concurso especial fora da época (a Quina Friday não é a Quina de São João), os rascunhos (padrões novos,
 * fora das pendências, o filtro e o rodapé), o menu do app na Loteria (a pendência que abre o menu, o preenchimento rápido,
 * a volta à página inicial depois de parada) e o cadeado menor.
 */
class Novidades045Test {

    private val hoje = LocalDate.of(2026, 12, 1)

    private fun arquivo(vararg caminhos: String): File =
        caminhos.map { File(it) }.firstOrNull { it.exists() } ?: error("Arquivo não encontrado: ${caminhos.toList()}")

    private fun rascunho(id: String, m: Modalidade, concurso: Int, numeros: List<Int>) =
        Aposta(id, 0, m, concurso, hoje, valor = 300, numeros = numeros, criadaEm = 1_000L)

    @Test
    fun nomeDoEspecialForaDaEpoca() {
        // A Quina Friday (7173, 29/11/2026): o nome dela, não "Quina de São João".
        assertEquals("Quina Friday", Especiais.nome(Modalidade.QUINA, 7173, LocalDate.of(2026, 11, 29)))
        // Um especial da Quina em novembro sem nome conhecido: o genérico.
        assertEquals("Concurso especial da Quina", Especiais.nome(Modalidade.QUINA, 7300, LocalDate.of(2026, 11, 20)))
        // Em junho, perto de 24/06: a Quina de São João.
        assertEquals("Quina de São João", Especiais.nome(Modalidade.QUINA, 7400, LocalDate.of(2027, 6, 24)))
        assertTrue(Especiais.daEpoca(Modalidade.QUINA, LocalDate.of(2027, 6, 10)))
        assertFalse(Especiais.daEpoca(Modalidade.QUINA, LocalDate.of(2026, 11, 29)))
        // A Mega da Virada atravessa o ano (sorteio em 01/01): ainda é a época.
        assertTrue(Especiais.daEpoca(Modalidade.MEGA_SENA, LocalDate.of(2027, 1, 1)))
        assertEquals("Mega da Virada", Especiais.nome(Modalidade.MEGA_SENA, 3100, LocalDate.of(2027, 1, 1)))
        // O especial de maio da Mega-Sena não é a Mega da Virada.
        assertEquals("Concurso especial da Mega-Sena", Especiais.nome(Modalidade.MEGA_SENA, 3000, LocalDate.of(2026, 5, 20)))
        // Sem o dia: o de sempre (não dá para saber).
        assertEquals("Quina de São João", Especiais.nome(Modalidade.QUINA, 7500, null))
    }

    @Test
    fun parametrosNovos() {
        val p = Parametros()
        assertTrue(p.excluirRascunhosVencidos)
        assertTrue(p.permitirRascunhos)
        assertFalse(p.efetivacaoRapida)
        // A escolha guardada na 0.44 (desligado, o padrão de lá) não vale mais: o nome guardado mudou.
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val antigo = json.decodeFromString(Parametros.serializer(), "{\"excluirRascunhosVencidos\":false}")
        assertTrue(antigo.excluirRascunhosVencidos)
        val novo = json.encodeToString(Parametros.serializer(), p.copy(excluirRascunhosVencidos = false))
        assertTrue(novo, novo.contains("\"excluirRascunhosDoConcursoPassado\":false"))
        assertFalse(json.decodeFromString(Parametros.serializer(), novo).excluirRascunhosVencidos)
    }

    @Test
    fun saidaComRascunhosDesligados() {
        val completa = rascunho("a", Modalidade.QUINA, 7180, listOf(1, 2, 3, 4, 5))
        // Desligado: o volante novo completo é descartado, com o aviso; o rascunho que já existia continua.
        assertEquals(Saida.Descartada(AVISO_SEM_RASCUNHOS), saidaDaTela(completa, null, nova = true, permitir = false))
        assertEquals(Saida.EmAndamento(null), saidaDaTela(completa, completa, nova = false, permitir = false))
        assertEquals("Aposta descartada: os rascunhos estão desligados (Ajustes > Parâmetros).", AVISO_SEM_RASCUNHOS)
    }

    @Test
    fun rascunhosForaDasPendenciasEFiltro() {
        val q = rascunho("q", Modalidade.QUINA, 7180, listOf(1, 2, 3, 4, 5))
        val m = rascunho("m", Modalidade.MEGA_SENA, 3000, listOf(1, 2, 3, 4, 5, 6))
        val e = Estado(cadastroConcluido = true, cadastradoEm = hoje.withDayOfMonth(1), apostas = listOf(q, m))
        assertTrue(Pendencias.de(e, hoje.atTime(23, 0)).none { it.chave.startsWith("rascunho-") })
        assertTrue(resumoDasPendencias(e, Pendencias.de(e, hoje.atTime(23, 0))).none { it.destino.startsWith("rascunhos") })
        // O filtro: todas ou uma modalidade; o endereço do atalho leva a modalidade.
        assertEquals(2, rascunhosDoFiltro(Operacoes.rascunhos(e), null).size)
        assertEquals(listOf("q"), rascunhosDoFiltro(Operacoes.rascunhos(e), Modalidade.QUINA).map { it.id })
        assertEquals("rascunhos?modalidade=QUINA", rotaDosRascunhos(Modalidade.QUINA))
        assertEquals("rascunhos", rotaDosRascunhos(null))
        assertEquals("Rascunhos da Quina", tituloDoAtalhoDosRascunhos(Modalidade.QUINA))
        // O rodapé e o Excluir.
        assertEquals("2 jogos", contadorDeJogos(2))
        assertEquals("1 aposta", contadorDeApostas(1))
        assertEquals("3 apostas", contadorDeApostas(3))
        assertEquals("Excluir os 2 rascunhos?", tituloDaExclusaoDeRascunhos(2))
        assertEquals("Excluir o rascunho?", tituloDaExclusaoDeRascunhos(1))
        assertEquals("2 rascunhos excluídos.", avisoDaExclusaoDeRascunhos(2))
    }

    @Test
    fun menuDaLoteria() {
        // "Apostas não efetivadas" abre a Loteria com o menu e o "Efetivar apostas" em destaque.
        assertEquals("caixa?menu=efetivar", ROTA_MENU_EFETIVAR)
        assertEquals("Apostas não efetivadas", TipoDoResumo.CONFIRMAR.rotulo)
        // O preenchimento rápido: as mensagens pelo que o script preencheu.
        assertEquals("CPF e senha preenchidos. Toque em entrar no site.", mensagemDoPreenchimento("cpf,senha"))
        assertEquals("CPF preenchido. Na tela da senha, toque de novo em Preenchimento rápido.", mensagemDoPreenchimento("cpf"))
        assertEquals("Senha preenchida. Toque em entrar no site.", mensagemDoPreenchimento("senha"))
        assertEquals("Não achei os campos de CPF e senha nesta página. Abra a tela de entrar do site da Caixa.", mensagemDoPreenchimento(""))
        assertEquals("A página não respondeu. Espere ela abrir e tente de novo.", mensagemDoPreenchimento(null))
        assertEquals("12345678901", numerosDoCpf("123.456.789-01 9"))
        // Um minuto parada: a página inicial ao voltar; o cadeado com 72% do ícone.
        assertEquals(60_000L, OCIOSIDADE_MS)
        assertEquals(0.72f, ESCALA_DO_CADEADO, 0.001f)
        val js = arquivo("src/main/assets/caixa/preencher.js", "app/src/main/assets/caixa/preencher.js").readText()
        assertTrue(js.contains("type") && js.contains("password") && js.contains("cpf") && js.contains("dispatchEvent"))
    }

    @Test
    fun concursoQueFechouNoSite() {
        val e0 = Estado(cadastroConcluido = true, cadastradoEm = hoje.withDayOfMonth(1))
        val r = rascunho("r", Modalidade.QUINA, 7180, listOf(3, 18, 26, 54, 80))
        val e = Operacoes.registrarAposta(Operacoes.salvarRascunho(e0, r), "r", hoje, 2_000L)
        val a = e.apostas.single { it.id == "r" }
        assertTrue(a.registrada)
        // A aposta sai (o valor volta ao saldo) e a cópia do jogo fica nos Rascunhos, no concurso seguinte.
        val (x, copia) = Operacoes.concursoFechouNoSite(e, a, listOf("r"), 7181, hoje, 3_000L)
        assertTrue(x.apostas.none { it.id == "r" })
        assertEquals(Operacoes.saldo(e0), Operacoes.saldo(x))
        assertEquals(7181, copia!!.concurso)
        assertFalse(copia.registrada)
        assertEquals(a.numeros, copia.numeros)
        assertEquals(listOf(copia.id), Operacoes.rascunhos(x).map { it.id })
        // Sem o número do site: o concurso de depois.
        assertEquals(7181, Operacoes.concursoFechouNoSite(e, a, listOf("r"), 0, hoje, 3_000L).second!!.concurso)
        // Com os rascunhos desligados, o jogo é perdido.
        val desligado = e.copy(config = e.config.copy(parametros = e.config.parametros.copy(permitirRascunhos = false)))
        val (y, nada) = Operacoes.concursoFechouNoSite(desligado, a, listOf("r"), 7181, hoje, 3_000L)
        assertNull(nada)
        assertTrue(y.apostas.isEmpty())
        // A Quina Friday (7173, R$ 2,50): a cópia no 7174 volta ao preço de sempre.
        val f = rascunho("f", Modalidade.QUINA, 7173, listOf(1, 2, 3, 4, 5)).copy(valor = 250)
        val ef = Operacoes.registrarAposta(Operacoes.salvarRascunho(e0, f), "f", hoje, 2_000L)
        val cf = Operacoes.concursoFechouNoSite(ef, ef.apostas.single(), listOf("f"), 7174, hoje, 3_000L).second!!
        assertEquals(Operacoes.precoSimples(ef, Modalidade.QUINA, 7174), cf.valor)
        // Os textos do fim do lote.
        assertEquals(
            "1 aposta não pôde ser feita: o concurso já fechou no site. Uma cópia foi para os Rascunhos, no próximo concurso, e o valor voltou ao saldo.",
            textoDasFechadas(1, 1),
        )
        assertEquals(
            "2 apostas não puderam ser feitas: o concurso já fechou no site. Com os rascunhos desligados, elas foram perdidas; o valor voltou ao saldo.",
            textoDasFechadas(2, 0),
        )
        assertNull(textoDasFechadas(0, 0))
        assertEquals(
            "1 no carrinho (1 aposta confirmada no app). 1 aposta não pôde ser feita: o concurso já fechou no site. Uma cópia foi para os Rascunhos, no próximo concurso, e o valor voltou ao saldo.",
            textoDoFimDoLote(FimDoLote(foram = 1, confirmadas = 1, falharam = 0, fechadas = 1, copiadas = 1)),
        )
        val js = arquivo("src/main/assets/caixa/transcrever.js", "app/src/main/assets/caixa/transcrever.js").readText()
        assertTrue(js.contains("function ConcursoPassou(") && js.contains("proximoConcurso: e.proximoConcurso || 0"))
    }
}
