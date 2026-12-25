package io.github.marcosfaria94.bolao.ui

import io.github.marcosfaria94.bolao.domain.Calculadora
import io.github.marcosfaria94.bolao.domain.Modalidade
import io.github.marcosfaria94.bolao.domain.NumerosNotaveis
import io.github.marcosfaria94.bolao.domain.ResumoDoConcurso
import io.github.marcosfaria94.bolao.domain.TIMES
import io.github.marcosfaria94.bolao.domain.timeDoCoracao
import io.github.marcosfaria94.bolao.domain.indices.ParametrosK
import io.github.marcosfaria94.bolao.ui.aposta.nomeDoTimeSorteado
import io.github.marcosfaria94.bolao.ui.jogos.TECLAS_INOCUAS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.zip.GZIPInputStream
import kotlin.math.abs

/** Os pedidos da 0.39: k1 sem o IPCA, só o lote na Caixa, Times notáveis, seletor, "~" (o cadeado copiado do site saiu na 0.46). */
class Novidades039Test {

    private fun arquivo(vararg caminhos: String): File = caminhos.map { File(it) }.first { it.exists() }

    @Test
    fun vendasDeNovoComoNa13() {
        val atual = ParametrosK.ler(arquivo("src/main/assets/parametros_k.json", "app/src/main/assets/parametros_k.json").readText())
        val v13 = ParametrosK.ler(arquivo("src/test/resources/parametros_k_v1_3.json", "app/src/test/resources/parametros_k_v1_3.json").readText())
        assertEquals("1.6", atual.versao)
        assertNull(atual.correcao)
        // O modelo de vendas e as regras: iguais aos da 1.3, menos a fatia dos prêmios (desde a 1.6, a da MP 1.407).
        assertEquals(v13.modalidades, atual.modalidades.mapValues { (_, m) -> m.copy(fracPremio = m.fracPremioNo(1), fracPremioAnteriores = emptyList()) })
        assertEquals(v13.irAliquota, atual.irAliquota, 0.0)
        assertEquals(v13.limiteIsencao, atual.limiteIsencao, 0.0)
    }

    // A faixa do carrinho (tituloDoCarrinho) saiu na 0.44: a aposta que entra no carrinho já fica confirmada.

    @Test
    fun porcentagemComTil() {
        assertEquals("~100%", Calculadora.porcentagem(0.999_999))
        assertEquals("~34,3%", Calculadora.porcentagem(0.343))
        assertEquals("~0,00296%", Calculadora.porcentagem(0.000_029_6))
        assertEquals("0%", Calculadora.porcentagem(0.0))
        // Sem o "Certeza": a chance nunca chega a 100%.
        assertEquals("1 em 1", Calculadora.umEm(0.999_999_9))
        assertEquals(setOf(',', '.', ' ', '-'), TECLAS_INOCUAS)
    }

    @Test
    fun timesNotaveis() {
        // A busca do time pelo nome (agora num mapa): cada time da lista se acha pelo próprio nome, com ou sem acento.
        for (t in TIMES) assertEquals(t, timeDoCoracao(t.caixa))
        assertEquals("Vasco da Gama / RJ", nomeDoTimeSorteado("VASCO DA GAMA/RJ"))
        assertNotNull(timeDoCoracao("vasco da gama / rj"))
        assertNull(timeDoCoracao("TIME QUE NÃO EXISTE/XX"))
        // Os Times notáveis com o histórico embutido da Timemania: a conta e os nomes dos 80 times em pouco tempo.
        val pasta = arquivo("src/main/assets/historico", "app/src/main/assets/historico")
        val linhas = GZIPInputStream(File(pasta, "${Modalidade.TIMEMANIA.slugApi}.jsonl.gzip").inputStream()).bufferedReader().readLines()
        val resumos = linhas.mapNotNull { ResumoDoConcurso.daLinha(it) }
        val inicio = System.nanoTime()
        val times = NumerosNotaveis.grupos(Modalidade.TIMEMANIA, resumos).first { it.titulo == NumerosNotaveis.TITULO_TIMES }
        val nomes = times.itens.map { nomeDoTimeSorteado(it.rotulo) }
        val ms = (System.nanoTime() - inicio) / 1_000_000
        assertTrue("os Times notáveis levaram $ms ms", ms < 2_000)
        assertTrue(times.itens.size >= 70)
        assertEquals(times.itens.size, nomes.toSet().size)
        // O atraso: o time do último concurso tem atraso 0.
        assertTrue(times.itens.any { it.atraso == 0 })
        assertTrue(abs(times.itens.sumOf { it.vezes } - times.concursos) == 0)
    }
}
