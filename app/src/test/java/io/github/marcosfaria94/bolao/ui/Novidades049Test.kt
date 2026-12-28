package io.github.marcosfaria94.bolao.ui

import io.github.marcosfaria94.bolao.data.Aposta
import io.github.marcosfaria94.bolao.data.DadosDeExemplo
import io.github.marcosfaria94.bolao.domain.Modalidade
import io.github.marcosfaria94.bolao.ui.painel.concursosDeCadaJogo
import io.github.marcosfaria94.bolao.ui.painel.textoDasRepeticoes
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

/** 0.49: em quantos concursos diferentes cada jogo já foi feito. */
class Novidades049Test {
    private val hoje = LocalDate.of(2026, 12, 28)
    private val vazio = DadosDeExemplo.gerar(hoje, hoje.atTime(12, 0).toInstant(ZoneOffset.UTC).toEpochMilli(), ZoneOffset.UTC, semente = 7)
        .copy(apostas = emptyList())

    private fun aposta(id: String, m: Modalidade, concurso: Int, numeros: List<Int>, registrada: Boolean = true) = Aposta(
        id = id, numero = 1, modalidade = m, concurso = concurso, dataAposta = hoje, valor = 300, registrada = registrada, criadaEm = 1, numeros = numeros,
    )

    @Test
    fun contaOsConcursosDiferentes() {
        val jogo = listOf(1, 2, 3, 4, 5)
        val estado = vazio.copy(
            apostas = listOf(
                aposta("a", Modalidade.QUINA, 7001, jogo),
                aposta("b", Modalidade.QUINA, 7002, jogo.reversed()),
                // Duas vezes no mesmo concurso conta uma; o rascunho e o outro jogo não contam.
                aposta("c", Modalidade.QUINA, 7002, jogo),
                aposta("d", Modalidade.QUINA, 7003, jogo, registrada = false),
                aposta("e", Modalidade.QUINA, 7003, listOf(1, 2, 3, 4, 6)),
            ),
        )
        assertEquals(mapOf("a" to 2, "b" to 2, "c" to 2, "e" to 1), concursosDeCadaJogo(estado))
        assertEquals(listOf("Jogado em 1 concurso", "Jogado em 3 concursos"), listOf(textoDasRepeticoes(1), textoDasRepeticoes(3)))
    }
}
