package io.github.marcosfaria94.bolao.ui

import io.github.marcosfaria94.bolao.data.Aposta
import io.github.marcosfaria94.bolao.data.Apuracao
import io.github.marcosfaria94.bolao.domain.Modalidade
import io.github.marcosfaria94.bolao.ui.painel.Agrupamento
import io.github.marcosfaria94.bolao.ui.painel.FiltroDosAnteriores
import io.github.marcosfaria94.bolao.ui.painel.ResultadoDoJogo
import io.github.marcosfaria94.bolao.ui.painel.agruparAnteriores
import io.github.marcosfaria94.bolao.ui.painel.concursosAnteriores
import io.github.marcosfaria94.bolao.ui.painel.semJogosIguais
import io.github.marcosfaria94.bolao.ui.painel.textoDosQueFicam
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

/** 0.48: o filtro em tela própria, o agrupamento e o "Jogar novamente" dos jogos anteriores. */
class Novidades048Test {
    private val hoje = LocalDate.of(2026, 12, 28)

    private fun aposta(id: String, m: Modalidade, concurso: Int, dia: LocalDate, numeros: List<Int>) = Aposta(
        id = id, numero = 1, modalidade = m, concurso = concurso, dataAposta = dia, dataSorteio = dia, valor = 300, registrada = true,
        criadaEm = 1, numeros = numeros, apuracao = Apuracao(acertos = "1/5", premio = 0, conferidaEm = 1, confirmadaEm = 1),
    )

    private val lista = listOf(
        aposta("a", Modalidade.QUINA, 3010, LocalDate.of(2026, 12, 20), listOf(1, 2, 3, 4, 5)),
        aposta("b", Modalidade.QUINA, 3012, LocalDate.of(2026, 12, 27), listOf(5, 4, 3, 2, 1)),
        aposta("c", Modalidade.MEGA_SENA, 3010, LocalDate.of(2026, 12, 27), listOf(1, 2, 3, 4, 5, 6)),
    )

    private fun grupos(ag: Agrupamento) =
        agruparAnteriores(concursosAnteriores(lista), ag, hoje).map { g -> g.titulo to g.concursos.flatMap { it.apostas }.map { it.id } }

    @Test
    fun osTresAgrupamentos() {
        assertEquals(Agrupamento.DATA, Agrupamento.entries.first())
        assertEquals(listOf("Ontem", "20/12/2026"), grupos(Agrupamento.DATA).map { it.first })
        assertEquals(setOf("b", "c"), grupos(Agrupamento.DATA).first().second.toSet())
        val porModalidade = grupos(Agrupamento.MODALIDADE).toMap()
        assertEquals(mapOf("Quina" to listOf("b", "a"), Modalidade.MEGA_SENA.nome to listOf("c")), porModalidade)
        assertEquals(listOf("Concurso 3012", "Concurso 3010"), grupos(Agrupamento.CONCURSO).map { it.first })
        assertEquals(setOf("a", "c"), grupos(Agrupamento.CONCURSO).last().second.toSet())
    }

    @Test
    fun oFiltroMarcaVarios() {
        val todas = listOf(Modalidade.MEGA_SENA, Modalidade.QUINA, Modalidade.LOTOFACIL)
        val f = FiltroDosAnteriores().comModalidade(Modalidade.QUINA, todas).comMes(YearMonth.of(2026, 12)).copy(resultado = ResultadoDoJogo.PREMIADO)
        assertEquals("Quina · Dez/2026 · Premiado", f.resumo())
        assertEquals("Todas modalidades · Todo período · Todo resultado", FiltroDosAnteriores().resumo())
        assertTrue(f.comModalidade(Modalidade.QUINA, todas).modalidades.isEmpty())
        // Marcar todas é o mesmo que "Todas".
        assertTrue(todas.fold(FiltroDosAnteriores()) { x, m -> x.comModalidade(m, todas) }.ehPadrao)
    }

    @Test
    fun oMesmoJogoVaiUmaVezSo() {
        assertEquals(listOf("a", "c"), semJogosIguais(lista).map { it.id })
        assertNull(textoDosQueFicam(0, emptyList()))
        assertEquals("1 jogo selecionado é igual a outro e entra uma vez só.\n\n2 jogos ficam de fora. Motivo.", textoDosQueFicam(1, listOf("Motivo.", "Motivo.")))
    }
}
