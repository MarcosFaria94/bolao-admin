package io.github.marcosfaria94.bolao.ui.aposta

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import io.github.marcosfaria94.bolao.data.Aposta
import io.github.marcosfaria94.bolao.data.Estado
import io.github.marcosfaria94.bolao.data.Operacoes
import io.github.marcosfaria94.bolao.data.Repositorio
import io.github.marcosfaria94.bolao.data.novoId
import io.github.marcosfaria94.bolao.data.palpite
import io.github.marcosfaria94.bolao.domain.Concurso
import io.github.marcosfaria94.bolao.domain.ConcursoEspecial
import io.github.marcosfaria94.bolao.domain.Formato
import io.github.marcosfaria94.bolao.domain.Modalidade
import io.github.marcosfaria94.bolao.domain.Volante
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * A aposta em andamento da modalidade (a mais recente), que o volante da página do jogo abre.
 * Sem nenhuma, o volante começa vazio, numa aposta nova.
 *
 * Desde a 0.27, os concursos especiais têm a página deles: com [especial] (o número do concurso), só a
 * aposta em andamento desse concurso; sem ele, nenhuma dos concursos especiais que aparecem à parte nos
 * Jogos ([separados]).
 */
fun rascunhoDa(estado: Estado, m: Modalidade, especial: Int? = null, separados: Set<Int> = emptySet()): Aposta? =
    Operacoes.rascunhos(estado).firstOrNull {
        it.modalidade == m && if (especial != null) it.concurso == especial else it.concurso !in separados
    }

/**
 * Aposta nova da modalidade, com o volante vazio e o preço de Ajustes. Se o [ultimo] concurso
 * (dos índices) já diz qual é o próximo (de hoje em diante), ele já vem preenchido; na Loteca o
 * editor busca na Caixa também os jogos do concurso.
 */
fun novaAposta(estado: Estado, m: Modalidade, ultimo: Concurso?, hoje: LocalDate, agora: Long, especial: ConcursoEspecial? = null): Aposta {
    val atual = m != Modalidade.LOTECA && proximoAtual(ultimo, hoje)
    // Concurso especial (desde a 0.27): o número, o dia e o prêmio anunciados pela Caixa.
    if (especial != null) {
        return novaAposta(estado, m, null, hoje, agora).copy(
            concurso = especial.concurso,
            dataSorteio = especial.dia,
            premioEstimado = especial.premioEstimado,
            valor = Operacoes.precoSimples(estado, m, especial.concurso),
        )
    }
    val concurso = if (atual) ultimo?.proximoNumero ?: 0 else 0
    return Aposta(
        id = novoId(),
        numero = 0,
        modalidade = m,
        concurso = concurso,
        dataAposta = hoje,
        dataSorteio = if (atual) ultimo?.proximaData else null,
        premioEstimado = if (atual) ultimo?.premioEstimadoProximo else null,
        // O preço de Ajustes ou, num concurso com outro preço (desde a 0.44, ex.: a Quina Friday), o dele.
        valor = Operacoes.precoSimples(estado, m, concurso),
        // Super Sete: as 7 colunas sem número (-1), como depois do "Limpar".
        numeros = if (m.formato == Formato.COLUNAS) List(Volante.COLUNAS_SUPER_SETE) { -1 } else emptyList(),
        fracoesFederal = if (m == Modalidade.FEDERAL) 10 else null,
        criadaEm = agora,
    )
}

/**
 * A aposta seguinte do volante, logo depois do registro de [registrada] (desde a 0.25 a página do jogo
 * continua no volante, para mais apostas): o volante vazio, no mesmo concurso (com o dia do sorteio, o
 * prêmio e os jogos da Loteca) e com o preço de Ajustes. Na teimosinha, [registrada] é a do primeiro concurso.
 */
fun proximaAposta(estado: Estado, registrada: Aposta, hoje: LocalDate, agora: Long): Aposta =
    novaAposta(estado, registrada.modalidade, null, hoje, agora).copy(
        concurso = registrada.concurso,
        dataSorteio = registrada.dataSorteio,
        premioEstimado = registrada.premioEstimado,
        jogosLoteca = registrada.jogosLoteca,
        valor = if (registrada.modalidade == Modalidade.FEDERAL) estado.config.preco(registrada.modalidade)
        else Operacoes.precoSimples(estado, registrada.modalidade, registrada.concurso),
    )

/**
 * O próximo concurso do [ultimo] ainda é o que a Caixa está recebendo: a data dele é de hoje em
 * diante ou, sem a data (não divulgada logo depois do sorteio), o último sorteio foi há pouco.
 */
fun proximoAtual(ultimo: Concurso?, hoje: LocalDate): Boolean {
    val u = ultimo ?: return false
    val d = u.proximaData
    return if (d != null) !d.isBefore(hoje) else u.proximoNumero != null && u.data?.let { !it.isBefore(hoje.minusDays(DIAS_SEM_DATA)) } == true
}

/** Sem a data do próximo sorteio, o próximo número ainda vale até tantos dias depois do último sorteio. */
private const val DIAS_SEM_DATA = 2L

/** O volante está completo: todas as dezenas (e os trevos, o time ou o mês); na Federal, o bilhete e as frações. */
fun volanteCompleto(a: Aposta): Boolean =
    if (a.modalidade.formato == Formato.FEDERAL) !a.bilheteFederal.isNullOrBlank() && (a.fracoesFederal ?: 0) in 1..10
    else Volante.pendencias(a.modalidade, a.palpite).isEmpty()

/**
 * Regra do rascunho: ao sair da tela, a aposta só fica em "Em andamento" com o volante completo
 * (ou, nas apostas de versões antigas, com o comprovante da Caixa anexado). Faltando dezena, é
 * descartada. Desde a 0.10 o comprovante da Caixa vem depois do registro (aba Comprovantes).
 */
fun ficaEmAndamento(a: Aposta): Boolean = a.comprovante != null || volanteCompleto(a)

/** Já há alguma escolha no volante (descartar uma aposta assim merece um aviso). */
fun algoEscolhido(a: Aposta): Boolean = when (a.modalidade.formato) {
    Formato.NUMEROS -> a.numeros.isNotEmpty() || a.trevos.isNotEmpty()
    Formato.COLUNAS -> a.numeros.any { it >= 0 }
    Formato.LOTECA -> a.palpitesLoteca.any { it.isNotBlank() }
    Formato.FEDERAL -> !a.bilheteFederal.isNullOrBlank()
}

/** Como fica a aposta ao sair da tela (e o aviso para o Administrador, quando há). */
sealed interface Saida {
    /** Registrada, ou já descartada pelo botão: nada a fazer. */
    data object Nada : Saida

    /** Fica (ou continua) em "Em andamento". */
    data class EmAndamento(val aviso: String?) : Saida

    /** Descartada (sai de "Em andamento", se estava lá). */
    data class Descartada(val aviso: String?) : Saida
}

/** O aviso do volante completo que sai da página com os rascunhos desligados (desde a 0.45). */
const val AVISO_SEM_RASCUNHOS = "Aposta descartada: os rascunhos estão desligados (Ajustes > Parâmetros)."

/**
 * O que acontece com a aposta [a] ao sair da tela. [gravada] = como ela está no app agora (null =
 * ainda não gravada); [nova] = a tela foi aberta como aposta nova. [permitir] (desde a 0.45, o parâmetro "Permitir
 * rascunhos"): desligado, o volante completo que ainda não era rascunho é descartado (o rascunho aberto continua).
 */
fun saidaDaTela(a: Aposta, gravada: Aposta?, nova: Boolean, permitir: Boolean = true): Saida = when {
    gravada?.registrada == true -> Saida.Nada
    ficaEmAndamento(a) && !permitir && gravada == null -> Saida.Descartada(AVISO_SEM_RASCUNHOS)
    ficaEmAndamento(a) -> Saida.EmAndamento(
        // Desde a 0.45 o aviso diz onde o rascunho fica (até a 0.44, "Aposta em andamento: falta registrar.").
        if (!nova) null
        else if (volanteCompleto(a)) AVISO_RASCUNHO_GUARDADO else "Aposta em andamento: falta completar o volante.",
    )
    else -> Saida.Descartada(
        if (gravada != null || algoEscolhido(a)) {
            "Aposta descartada: " + (if (a.modalidade.formato == Formato.FEDERAL) "o bilhete" else "o volante") + " ficou incompleto."
        } else {
            null
        },
    )
}

/**
 * A aposta do volante da página do jogo (nova ou em andamento). Enquanto a página está aberta (e
 * também com os Detalhes abertos por cima), a aposta fica aqui
 * (e sobrevive a girar o celular); cada mudança que a deixa valendo (volante completo ou
 * comprovante anexado) já é gravada em "Em andamento". Ao sair da tela vale a regra
 * ([saidaDaTela]): fica em andamento com o volante completo ou o comprovante; senão, é descartada.
 */
class ApostaEmEdicao(
    private val repo: Repositorio,
    private val escopo: CoroutineScope,
    inicial: Aposta,
    private var nova: Boolean,
) : ViewModel() {
    var aposta by mutableStateOf(inicial)
        private set

    /** As apostas registradas nesta página (desde a 0.25: o aviso do comprovante que falta, no alto do volante). */
    val registradasAqui = mutableStateListOf<String>()

    /** Descartada pelo botão "Descartar rascunho" (ou em outra tela): ao sair, nada mais a fazer. */
    private var descartada = false

    /** As versões que esta página abriu ou gravou: outra versão gravada veio de outra tela. */
    private val conhecidas = mutableListOf(inicial)

    /** Já foi vista gravada em "Em andamento" (aberta de lá, ou gravada por esta página). */
    private var vistaGravada = !nova

    fun mudar(novo: Aposta) {
        aposta = novo
        if (ficaEmAndamento(novo)) {
            conhecidas += novo
            if (conhecidas.size > 50) conhecidas.removeAt(1)
            repo.enfileirar { e -> if (!podeGuardar(e, novo)) e else Operacoes.salvarRascunho(e, novo) }
        }
    }

    /** A aposta [a] pode ficar gravada como rascunho: não foi registrada e os rascunhos estão permitidos (ou ela já era um). */
    private fun podeGuardar(e: Estado, a: Aposta): Boolean {
        val gravada = e.apostas.firstOrNull { it.id == a.id }
        return gravada?.registrada != true && (e.parametros.permitirRascunhos || gravada != null)
    }

    /**
     * A mesma aposta pode ser aberta por cima desta página (pelo aviso do celular, por exemplo) e
     * mudada lá. Quando a página volta, ela confere a aposta gravada ([gravada]): uma versão que não
     * veio daqui passa a ser a do volante (para não desfazer, ao sair, o que foi feito na outra tela).
     * Devolve true se a aposta foi descartada na outra tela: a página não tem mais o que mostrar.
     */
    fun conferirGravada(gravada: Aposta?): Boolean {
        // Descartada aqui mesmo (o botão já fecha a página) ou já avisada: nada a fazer.
        if (descartada) return false
        when {
            gravada == null -> if (vistaGravada) {
                descartada = true
                return true
            }
            gravada.registrada -> Unit
            else -> {
                vistaGravada = true
                if (conhecidas.none { it == gravada }) {
                    aposta = gravada
                    conhecidas += gravada
                }
            }
        }
        return false
    }

    /**
     * O concurso do volante acompanha a Caixa enquanto a página está aberta: a página pode ter
     * aberto com um concurso que já foi sorteado (a consulta à Caixa chega depois) ou sem concurso
     * nenhum (dados velhos). [ultimo] e [proximo]: o último concurso e o próximo número, dos índices.
     * Devolve a aposta antes e depois, quando mudou (a mudança já vale, como as do volante).
     */
    fun acompanharConcurso(ultimo: Concurso?, proximo: Int?, hoje: LocalDate): Pair<Aposta, Aposta>? {
        val a = aposta
        if (descartada || a.registrada || proximo == null || a.modalidade == Modalidade.LOTECA) return null
        val doProximo = ultimo?.takeIf { it.proximoNumero == proximo }
        val p = Operacoes.ProximoConcurso(proximo, doProximo?.proximaData, doProximo?.premioEstimadoProximo)
        val sem = a.concurso == 0 && a.comprovante == null && proximoAtual(doProximo, hoje)
        if (!sem && !Operacoes.concursoDesatualizado(a, proximo)) {
            // A data (ou o prêmio) que a Caixa ainda não tinha divulgado chegou: completa, sem aviso.
            if (doProximo != null && a.concurso == proximo && a.comprovante == null &&
                ((a.dataSorteio == null && doProximo.proximaData != null) || (a.premioEstimado == null && doProximo.premioEstimadoProximo != null))
            ) {
                mudar(a.copy(dataSorteio = a.dataSorteio ?: doProximo.proximaData, premioEstimado = a.premioEstimado ?: doProximo.premioEstimadoProximo))
            }
            return null
        }
        val novo = Operacoes.noConcurso(a, p)
        mudar(novo)
        return a to novo
    }

    /**
     * Depois do registro (desde a 0.25): a página continua no volante, agora com a aposta [proxima] (vazia,
     * no mesmo concurso), para mais apostas. As [feitas] entram no aviso do comprovante que falta.
     */
    fun recomecar(proxima: Aposta, feitas: List<Aposta>) {
        registradasAqui += feitas.map { it.id }.filter { it !in registradasAqui }
        aposta = proxima
        descartada = false
        conhecidas.clear()
        conhecidas += proxima
        vistaGravada = false
        nova = true
    }

    /**
     * "Novo rascunho" (desde a 0.44, pedido do usuário: "permita que a mesma modalidade possa fazer vários rascunhos"): a
     * aposta do volante fica guardada como rascunho (com o volante completo ela já está) e o volante recomeça vazio, no
     * mesmo concurso, numa aposta nova ([proxima]). Os rascunhos ficam na tela Rascunhos (Painel de Jogos).
     */
    fun novoRascunho(proxima: Aposta) {
        val a = aposta
        if (ficaEmAndamento(a)) repo.enfileirar { e -> if (!podeGuardar(e, a)) e else Operacoes.salvarRascunho(e, a) }
        recomecar(proxima, emptyList())
    }

    /**
     * A aposta já registrada saiu do app por outro caminho (descartada antes da conferência, ou
     * excluída no modo individual): ao sair da página, não volta como rascunho.
     */
    fun esquecer() {
        descartada = true
    }

    /** "Descartar rascunho": apaga a aposta e o comprovante anexado (a não ser que já tenha sido registrada). */
    fun descartar() {
        descartada = true
        val a = aposta
        repo.enfileirar { e -> Operacoes.excluirRascunho(e, a.id) }
        a.comprovante?.let { repo.apagarSeSolto(it) }
    }

    override fun onCleared() {
        if (descartada) return
        val a = aposta
        escopo.launch {
            runCatching {
                var aviso: String? = null
                repo.atualizar { e ->
                    when (val s = saidaDaTela(a, e.apostas.firstOrNull { it.id == a.id }, nova, e.parametros.permitirRascunhos)) {
                        Saida.Nada -> e
                        is Saida.EmAndamento -> {
                            aviso = s.aviso
                            Operacoes.salvarRascunho(e, a)
                        }
                        is Saida.Descartada -> {
                            aviso = s.aviso
                            Operacoes.excluirRascunho(e, a.id)
                        }
                    }
                }
                // Sem o comprovante não há arquivo a apagar; um comprovante trocado já foi apagado na troca.
                aviso?.let { repo.avisar(it) }
            }
        }
    }
}
