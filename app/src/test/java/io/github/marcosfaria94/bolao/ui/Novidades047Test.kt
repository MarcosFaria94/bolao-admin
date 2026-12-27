package io.github.marcosfaria94.bolao.ui

import io.github.marcosfaria94.bolao.data.Aposta
import io.github.marcosfaria94.bolao.data.Apuracao
import io.github.marcosfaria94.bolao.data.Config
import io.github.marcosfaria94.bolao.data.DadosDeExemplo
import io.github.marcosfaria94.bolao.domain.Modalidade
import io.github.marcosfaria94.bolao.ui.home.jogosEmAndamento
import io.github.marcosfaria94.bolao.ui.painel.ConcursoAnterior
import io.github.marcosfaria94.bolao.ui.painel.FiltroDosAnteriores
import io.github.marcosfaria94.bolao.ui.painel.ResultadoDoJogo
import io.github.marcosfaria94.bolao.ui.painel.TODAS_MODALIDADES
import io.github.marcosfaria94.bolao.ui.painel.TODO_PERIODO
import io.github.marcosfaria94.bolao.ui.painel.anterioresDoFiltro
import io.github.marcosfaria94.bolao.ui.painel.concursosAnteriores
import io.github.marcosfaria94.bolao.ui.painel.etiquetaDoConcurso
import io.github.marcosfaria94.bolao.ui.painel.jogosAnteriores
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

/** 0.47: os jogos anteriores (o botão do Painel e a tela com o filtro). */
class Novidades047Test {
    private val hoje = LocalDate.of(2026, 12, 27)
    private val vazio = DadosDeExemplo.gerar(hoje, hoje.atTime(12, 0).toInstant(ZoneOffset.UTC).toEpochMilli(), ZoneOffset.UTC, semente = 7)
        .copy(apostas = emptyList())

    private fun aposta(id: String, m: Modalidade, concurso: Int, sorteio: LocalDate, premio: Long? = null, registrada: Boolean = true) = Aposta(
        id = id, numero = 1, modalidade = m, concurso = concurso, dataAposta = sorteio.minusDays(1), dataSorteio = sorteio,
        valor = Config().preco(m), registrada = registrada, criadaEm = 1,
        apuracao = premio?.let { Apuracao(acertos = "1/5", premio = it, conferidaEm = 1, confirmadaEm = 1) },
    )

    private val lista = listOf(
        aposta("a", Modalidade.QUINA, 7184, LocalDate.of(2026, 12, 11), premio = 0),
        aposta("b", Modalidade.QUINA, 7184, LocalDate.of(2026, 12, 11), premio = 7404),
        aposta("c", Modalidade.LOTOFACIL, 3830, LocalDate.of(2026, 11, 14), premio = 0),
        aposta("d", Modalidade.LOTOFACIL, 3863, LocalDate.of(2026, 12, 24)),
        aposta("e", Modalidade.MEGA_SENA, 3100, LocalDate.of(2026, 12, 31)),
        aposta("f", Modalidade.QUINA, 7180, LocalDate.of(2026, 12, 7), registrada = false),
    )
    private val estado = vazio.copy(apostas = lista)
    private val anteriores = jogosAnteriores(estado, hoje)
    private fun ids(f: FiltroDosAnteriores) = anterioresDoFiltro(anteriores, f, hoje).map { it.id }

    @Test
    fun soOsRegistradosJaSorteados() {
        assertEquals(listOf("a", "b", "c", "d"), anteriores.map { it.id })
        // Cada aposta registrada está no Painel ou nos anteriores, nunca nos dois.
        val emAndamento = jogosEmAndamento(estado, hoje).flatMap { it.apostas }.filter { it.registrada }.map { it.id }
        assertTrue(emAndamento.intersect(anteriores.map { it.id }.toSet()).isEmpty())
        assertEquals(lista.count { it.registrada }, emAndamento.size + anteriores.size)
    }

    @Test
    fun oFiltroComecaComTudo() {
        assertEquals(listOf("a", "b", "c", "d"), ids(FiltroDosAnteriores()))
        assertEquals(listOf("Todas modalidades", "Todo período"), listOf(TODAS_MODALIDADES, TODO_PERIODO))
        assertEquals(listOf("Todo resultado", "Premiado", "Não premiado"), ResultadoDoJogo.entries.map { it.rotulo })
    }

    @Test
    fun cadaParteDoFiltro() {
        assertEquals(listOf("a", "b"), ids(FiltroDosAnteriores(modalidade = Modalidade.QUINA)))
        assertEquals(listOf("c"), ids(FiltroDosAnteriores(mes = YearMonth.of(2026, 11))))
        assertEquals(listOf("b"), ids(FiltroDosAnteriores(resultado = ResultadoDoJogo.PREMIADO)))
        // O que ainda está em apuração ("d") não é "Não premiado".
        assertEquals(listOf("a", "c"), ids(FiltroDosAnteriores(resultado = ResultadoDoJogo.NAO_PREMIADO)))
        assertEquals(emptyList<String>(), ids(FiltroDosAnteriores(Modalidade.LOTOFACIL, YearMonth.of(2026, 12), ResultadoDoJogo.PREMIADO)))
    }

    @Test
    fun porConcursoDoMaisRecente() {
        val c = concursosAnteriores(anteriores)
        assertEquals(listOf(3863, 7184, 3830), c.map { it.concurso })
        assertEquals(listOf("Em apuração", "1 premiada", "Não premiada"), c.map { etiquetaDoConcurso(it, hoje).texto })
        val so = ConcursoAnterior(Modalidade.QUINA, 7184, hoje, listOf(lista[1]))
        assertEquals("Premiada", etiquetaDoConcurso(so, hoje).texto)
    }
}
