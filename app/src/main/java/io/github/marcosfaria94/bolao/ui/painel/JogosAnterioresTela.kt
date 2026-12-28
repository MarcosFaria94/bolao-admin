package io.github.marcosfaria94.bolao.ui.painel

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.marcosfaria94.bolao.bolao
import io.github.marcosfaria94.bolao.data.Aposta
import io.github.marcosfaria94.bolao.data.Estado
import io.github.marcosfaria94.bolao.data.Favorito
import io.github.marcosfaria94.bolao.data.Favoritos
import io.github.marcosfaria94.bolao.domain.Conferencia
import io.github.marcosfaria94.bolao.domain.Datas
import io.github.marcosfaria94.bolao.domain.Especiais
import io.github.marcosfaria94.bolao.domain.Formato
import io.github.marcosfaria94.bolao.domain.Limites
import io.github.marcosfaria94.bolao.domain.Modalidade
import io.github.marcosfaria94.bolao.ui.aposta.novaAposta
import io.github.marcosfaria94.bolao.ui.aposta.premiada
import io.github.marcosfaria94.bolao.ui.aposta.situacaoDe
import io.github.marcosfaria94.bolao.ui.aposta.tituloDaAposta
import io.github.marcosfaria94.bolao.ui.aposta.valorSemQuebra
import io.github.marcosfaria94.bolao.ui.comum.DialogoConfirmar
import io.github.marcosfaria94.bolao.ui.comum.Etiqueta
import io.github.marcosfaria94.bolao.ui.comum.EtiquetaSituacao
import io.github.marcosfaria94.bolao.ui.comum.Icones
import io.github.marcosfaria94.bolao.ui.comum.LocalAvisos
import io.github.marcosfaria94.bolao.ui.comum.SeloModalidade
import io.github.marcosfaria94.bolao.ui.comum.TarjaModalidade
import io.github.marcosfaria94.bolao.ui.comum.TomEtiqueta
import io.github.marcosfaria94.bolao.ui.comum.etiquetaDaAposta
import io.github.marcosfaria94.bolao.ui.comum.trazerAoAbrir
import io.github.marcosfaria94.bolao.ui.home.BotaoDoHistorico
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth

/** O endereço da tela dos jogos anteriores (desde a 0.47, o botão "Jogos anteriores" do Painel de Jogos). */
const val ROTA_ANTERIORES = "jogos-anteriores"

/** O título da tela e do botão. */
const val TITULO_ANTERIORES = "Jogos anteriores"

/** As opções que já vêm escolhidas no filtro (pedido do usuário). */
const val TODAS_MODALIDADES = "Todas modalidades"
const val TODO_PERIODO = "Todo período"

/** O resultado no filtro dos jogos anteriores. */
enum class ResultadoDoJogo(val rotulo: String) {
    TODOS("Todo resultado"),
    PREMIADO("Premiado"),
    NAO_PREMIADO("Não premiado"),
}

/**
 * Como a lista dos jogos anteriores é agrupada (desde a 0.48, o botão "Agrupar"; pedido do usuário, com a data primeiro). Só o
 * primeiro critério aparece na escolha; dentro do grupo, a data é seguida pela modalidade e os outros dois, pela data.
 */
enum class Agrupamento(val rotulo: String) {
    DATA("Data do jogo"),
    MODALIDADE("Modalidade"),
    CONCURSO("Concurso"),
}

const val SEM_ANTERIORES = "Nenhum jogo anterior. Os jogos vêm para cá depois de apurados."
const val NENHUM_NO_FILTRO = "Nenhum jogo com essas opções."
const val JOGAR_NOVAMENTE = "Jogar novamente"
const val DICA_DOS_ANTERIORES = "Segure um jogo para selecionar e jogar novamente no concurso atual."

/**
 * O filtro dos jogos anteriores: as modalidades e os meses do sorteio (desde a 0.48, vários de cada vez, como no Histórico;
 * vazio = todos) e o resultado. Começa sempre com tudo e só dura enquanto a tela está aberta (fica na raiz do app).
 */
data class FiltroDosAnteriores(
    val modalidades: Set<Modalidade> = emptySet(),
    val meses: Set<YearMonth> = emptySet(),
    val resultado: ResultadoDoJogo = ResultadoDoJogo.TODOS,
) : java.io.Serializable {
    val ehPadrao: Boolean get() = this == FiltroDosAnteriores()

    /** Marca ou desmarca a modalidade [m] ([todas] marcadas = "Todas"). */
    fun comModalidade(m: Modalidade, todas: List<Modalidade>): FiltroDosAnteriores {
        val novas = if (m in modalidades) modalidades - m else modalidades + m
        return copy(modalidades = if (novas.containsAll(todas)) emptySet() else novas)
    }

    /** Marca ou desmarca o mês [m]. */
    fun comMes(m: YearMonth): FiltroDosAnteriores = copy(meses = if (m in meses) meses - m else meses + m)

    /** "Todas modalidades · Todo período · Todo resultado", "Quina, Mega-Sena · Dez/2026 · Premiado". */
    fun resumo(): String = listOf(
        if (modalidades.isEmpty()) TODAS_MODALIDADES else modalidades.sortedBy { it.ordinal }.joinToString(", ") { it.nome },
        if (meses.isEmpty()) TODO_PERIODO else meses.sorted().joinToString(", ") { Datas.mesAnoCurto(it) },
        resultado.rotulo,
    ).joinToString(" · ")
}

/** Um concurso já apurado com as apostas dele (as que passaram pelo filtro). */
data class ConcursoAnterior(val modalidade: Modalidade, val concurso: Int, val sorteio: LocalDate?, val apostas: List<Aposta>)

/** Um grupo da lista: o título (a data ou o concurso) ou a [modalidade] (a tarja) e os concursos dele. */
data class GrupoDeAnteriores(val titulo: String, val modalidade: Modalidade?, val concursos: List<ConcursoAnterior>)

/** As apostas já apuradas (desde a 0.48, pedido do usuário: as sorteadas que ainda esperam a apuração não aparecem aqui). */
fun jogosAnteriores(e: Estado): List<Aposta> = e.apostas.filter { it.registrada && it.apuracao?.confirmadaEm != null }

/** O mês do jogo no filtro do período: o do sorteio (sem ele, o do dia da aposta). */
fun mesDoJogo(a: Aposta): YearMonth = YearMonth.from(a.dataSorteio ?: a.dataAposta)

/** Os [jogos] (já apurados) que o filtro [f] mostra. */
fun anterioresDoFiltro(jogos: List<Aposta>, f: FiltroDosAnteriores): List<Aposta> = jogos.filter { a ->
    val ganhou = (a.apuracao?.premio ?: 0) > 0
    (f.modalidades.isEmpty() || a.modalidade in f.modalidades) &&
        (f.meses.isEmpty() || mesDoJogo(a) in f.meses) &&
        when (f.resultado) {
            ResultadoDoJogo.TODOS -> true
            ResultadoDoJogo.PREMIADO -> ganhou
            ResultadoDoJogo.NAO_PREMIADO -> !ganhou
        }
}

/** Os [jogos] por concurso, o sorteio mais recente primeiro. */
fun concursosAnteriores(jogos: List<Aposta>): List<ConcursoAnterior> =
    jogos.groupBy { it.modalidade to it.concurso }
        .map { (k, lista) -> ConcursoAnterior(k.first, k.second, lista.firstNotNullOfOrNull { it.dataSorteio }, lista.sortedWith(compareBy({ it.dataAposta }, { it.criadaEm }, { it.numero }))) }
        .sortedWith(compareByDescending<ConcursoAnterior> { it.sorteio ?: LocalDate.MIN }.thenBy { it.modalidade.ordinal }.thenByDescending { it.concurso })

/** Os [concursos] (o mais recente primeiro) nos grupos do agrupamento [ag]; as datas e os concursos, do maior para o menor. */
fun agruparAnteriores(concursos: List<ConcursoAnterior>, ag: Agrupamento, hoje: LocalDate): List<GrupoDeAnteriores> = when (ag) {
    // Os concursos já vêm pela data e, no mesmo dia, pela modalidade.
    Agrupamento.DATA -> concursos.groupBy { it.sorteio }.map { (d, l) -> GrupoDeAnteriores(diaDoSorteio(d, hoje), null, l) }
    Agrupamento.MODALIDADE -> concursos.groupBy { it.modalidade }.toSortedMap(compareBy { it.ordinal }).map { (m, l) -> GrupoDeAnteriores(m.nome, m, l) }
    Agrupamento.CONCURSO -> concursos.groupBy { it.concurso }.toSortedMap(compareByDescending { it })
        .map { (n, l) -> GrupoDeAnteriores("Concurso $n", null, l) }
}

private fun diaDoSorteio(d: LocalDate?, hoje: LocalDate): String = d?.let { Datas.relativa(it, hoje) } ?: "Sem data"

/** O jogo da aposta [a] como um favorito (sem guardar): é assim que ele volta a ser apostado. */
fun jogoDaAposta(a: Aposta): Favorito = Favorito(a.id, a.modalidade, a.numeros, a.trevos, a.extra, a.criadaEm)

/** As [apostas] sem os jogos iguais (o mesmo jogo feito em vários concursos entra uma vez só). */
fun semJogosIguais(apostas: List<Aposta>): List<Aposta> =
    apostas.fold(emptyList()) { l, a -> if (l.any { Favoritos.mesmoJogo(jogoDaAposta(it), a) }) l else l + a }

/** O que faz dois jogos serem o mesmo (como [Favoritos.mesmoJogo]), para contar as repetições sem comparar todos com todos. */
private fun chaveDoJogo(a: Aposta): List<Any> = listOf(
    a.modalidade,
    if (a.modalidade.formato == Formato.COLUNAS) a.numeros else a.numeros.sorted(),
    a.trevos.sorted(),
    Conferencia.normalizar(a.extra.orEmpty()),
)

/**
 * Em quantos concursos diferentes cada jogo já foi feito (desde a 0.49, pedido do usuário), pelo id da aposta: contam todas as
 * registradas, também as que esperam o sorteio; o mesmo jogo duas vezes no mesmo concurso conta uma. Sem a Loteca: os mesmos
 * palpites, noutro concurso, são de outros times.
 */
fun concursosDeCadaJogo(e: Estado): Map<String, Int> =
    e.apostas.filter { it.registrada && Favoritos.podeFavoritar(it) }
        .groupBy(::chaveDoJogo)
        .flatMap { (_, l) ->
            val n = l.distinctBy { it.concurso }.size
            l.map { it.id to n }
        }
        .toMap()

/** "Jogado em 1 concurso", "Jogado em 3 concursos". */
fun textoDasRepeticoes(concursos: Int): String = if (concursos == 1) "Jogado em 1 concurso" else "Jogado em $concursos concursos"

/** O que a confirmação do "Jogar novamente" diz dos jogos que não vão: os [iguais] aos outros e os que ainda não dá. */
fun textoDosQueFicam(iguais: Int, impedimentos: List<String>): String? = listOfNotNull(
    when (iguais) {
        0 -> null
        1 -> "1 jogo selecionado é igual a outro e entra uma vez só."
        else -> "$iguais jogos selecionados são iguais a outros e entram uma vez só."
    },
    impedimentos.takeIf { it.isNotEmpty() }?.let {
        (if (it.size == 1) "1 jogo fica de fora. " else "${it.size} jogos ficam de fora. ") + it.distinct().joinToString(" ")
    },
).takeIf { it.isNotEmpty() }?.joinToString("\n\n")

/** A etiqueta do concurso fechado: "2 premiadas" se alguma ganhou; senão, a que ainda pede atenção; por fim, "Não premiada". */
fun etiquetaDoConcurso(c: ConcursoAnterior, hoje: LocalDate): Etiqueta {
    val ganhou = c.apostas.count { premiada(situacaoDe(it, hoje)) }
    if (ganhou > 0) return Etiqueta(if (c.apostas.size == 1) "Premiada" else if (ganhou == 1) "1 premiada" else "$ganhou premiadas", TomEtiqueta.OURO)
    val todas = c.apostas.map { etiquetaDaAposta(it, hoje) }
    return todas.firstOrNull { it.tom != TomEtiqueta.NEUTRO } ?: todas.first()
}

/**
 * Os jogos anteriores (desde a 0.47): os concursos já apurados. Desde a 0.48 (pedido do usuário), no alto, quantos são, o
 * "Agrupar" ([Agrupamento]; começa pela data) e o "Filtrar", que abre a tela do filtro ([FiltroDosAnterioresTela]) como no
 * Histórico; e segurar um jogo (ou um concurso) abre a seleção, com o "Jogar novamente" flutuando no rodapé, que registra os
 * jogos escolhidos no concurso atual, com a mesma confirmação dos favoritos. Cada concurso começa fechado e abre tocando
 * nele: as apostas, com os acertos cheios e os erros só no contorno. O valor do prêmio continua só na página da aposta.
 */
@Composable
fun JogosAnterioresTela(estado: Estado, filtro: FiltroDosAnteriores, abrir: (String) -> Unit) {
    val ctx = LocalContext.current
    val hoje = LocalDate.now()
    var agrupamento by rememberSaveable { mutableStateOf(Agrupamento.DATA) }
    val indices = remember { ctx.bolao.indices }
    val itens by indices.itens.collectAsStateWithLifecycle()
    val consultas by indices.consultas.collectAsStateWithLifecycle()
    val escopo = rememberCoroutineScope()
    val repo = remember { ctx.bolao.repo }
    val avisos = LocalAvisos.current
    val jogos = jogosAnteriores(estado)
    if (jogos.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Outlined.History, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(40.dp))
                Text(SEM_ANTERIORES, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
        }
        return
    }
    val visiveis = anterioresDoFiltro(jogos, filtro)
    val repeticoes = remember(estado.apostas) { concursosDeCadaJogo(estado) }
    val grupos = agruparAnteriores(concursosAnteriores(visiveis), agrupamento, hoje)
    // A seleção (segurar um jogo): null = sem seleção. A Loteca não entra: os jogos dela mudam a cada concurso.
    val podem = visiveis.filter(Favoritos::podeFavoritar).map { it.id }.toSet()
    var selecao by remember { mutableStateOf<Set<String>?>(null) }
    val marcados = selecao?.intersect(podem)
    BackHandler(enabled = marcados != null) { selecao = null }
    val aoMarcar = { ids: List<String>, marcar: Boolean -> selecao = marcados.orEmpty().let { if (marcar) it + ids else it - ids.toSet() } }
    var confirmar by remember { mutableStateOf<JogarNovamente?>(null) }

    /** A aposta do jogo no concurso atual (ou por que ainda não dá), como nos favoritos. */
    fun planoDo(a: Aposta): PlanoDoFavorito {
        val jogo = jogoDaAposta(a)
        val base = novaAposta(estado, a.modalidade, itens[a.modalidade]?.ultimo, hoje, System.currentTimeMillis())
        val sorteado = indices.situacao(a.modalidade, Instant.now(), itens, consultas).sorteado
        return PlanoDoFavorito(jogo, Favoritos.aposta(estado, jogo, base), impedimentoDoFavorito(estado, jogo, base.concurso, sorteado))
    }
    fun pedir(apostas: List<Aposta>) {
        val unicos = semJogosIguais(apostas)
        val (livres, presos) = unicos.map(::planoDo).partition { it.impedimento == null }
        // Os limites dos Parâmetros: o stop loss do mês e o saldo insuficiente.
        val limite = Limites.bloqueio(estado, livres.size, livres.sumOf { it.aposta.valor }, hoje)
        when {
            livres.isEmpty() -> escopo.launch { avisos.showSnackbar(presos.firstNotNullOfOrNull { it.impedimento } ?: "Nada para apostar.") }
            limite != null -> escopo.launch { avisos.showSnackbar(limite) }
            else -> confirmar = JogarNovamente(livres, textoDosQueFicam(apostas.size - unicos.size, presos.mapNotNull { it.impedimento }))
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            AltoDosAnteriores(visiveis.size, filtro, agrupamento, podeFiltrar = marcados == null, aoAgrupar = { agrupamento = it }) { abrir(ROTA_FILTRO_ANTERIORES) }
            if (podem.isNotEmpty() && marcados == null) Dica(DICA_DOS_ANTERIORES)
            // Com outro filtro ou outro agrupamento, a lista recomeça do alto.
            key(filtro, agrupamento) {
                LazyColumn(
                    Modifier.weight(1f).fillMaxWidth(),
                    // Com a seleção, um espaço a mais no fim: os botões flutuantes não cobrem o último jogo.
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = if (marcados != null) 96.dp else 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (grupos.isEmpty()) {
                        item(key = "nenhum") {
                            Text(NENHUM_NO_FILTRO, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(4.dp))
                        }
                    }
                    grupos.forEach { g ->
                        item(key = "grupo:${g.titulo}") { TituloDoGrupo(g) }
                        items(g.concursos, key = { "${it.modalidade}:${it.concurso}" }) { c ->
                            CartaoDoConcursoAnterior(
                                c, agrupamento, hoje, abrir,
                                repeticoes = repeticoes, podem = podem, selecao = marcados,
                                aoSegurar = { ids -> selecao = ids.toSet() },
                                aoMarcar = aoMarcar,
                            )
                        }
                    }
                }
            }
        }
        if (marcados != null) {
            BarraFlutuante(
                marcados.size, JOGAR_NOVAMENTE, Icones.Trevo, perigo = false,
                aoCancelar = { selecao = null },
                aoConfirmar = { pedir(visiveis.filter { it.id in marcados }) },
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp),
            )
        }
    }

    // A confirmação, com o aviso das apostas repetidas (o mesmo jogo já registrado no concurso atual).
    confirmar?.let { x ->
        val aviso = avisoDeRepeticao(x.planos.map { it.aposta to Favoritos.repetidas(estado, it.aposta) })
        DialogoConfirmar(
            titulo = if (x.planos.size == 1) "Jogar novamente?" else "Jogar novamente os ${x.planos.size} jogos?",
            texto = valorSemQuebra(listOfNotNull(aviso, textoDosFavoritos(x.planos.map { it.aposta }, estado.individual), x.ficam).joinToString("\n\n")),
            confirmar = if (aviso != null) "Apostar assim mesmo" else APOSTAR,
            aoConfirmar = {
                confirmar = null
                selecao = null
                escopo.launch {
                    try {
                        avisos.showSnackbar(mensagemDosFavoritos(registrarPlanos(repo, indices, x.planos), estado.individual))
                    } catch (t: Throwable) {
                        avisos.showSnackbar("Não foi possível apostar: ${t.message}")
                    }
                }
            },
            aoFechar = { confirmar = null },
        )
    }
}

/** Os jogos que vão para o concurso atual, esperando a confirmação, e o texto dos que não vão. */
private data class JogarNovamente(val planos: List<PlanoDoFavorito>, val ficam: String?)

/** O alto da tela: quantos jogos, o "Agrupar" e o "Filtrar"; embaixo, o que o filtro mostra e o agrupamento em uso. */
@Composable
private fun AltoDosAnteriores(
    quantos: Int,
    filtro: FiltroDosAnteriores,
    agrupamento: Agrupamento,
    podeFiltrar: Boolean,
    aoAgrupar: (Agrupamento) -> Unit,
    aoFiltrar: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Column(Modifier.padding(start = 20.dp, end = 16.dp, top = 8.dp, bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                contadorDeJogos(quantos),
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 19.sp, lineHeight = 24.sp),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            Box {
                BotaoDoHistorico("Agrupar", Icons.Outlined.AccountTree, descricao = "Agrupar os jogos", destaque = false) { menu = true }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    Agrupamento.entries.forEach { ag ->
                        DropdownMenuItem(
                            text = { Text(ag.rotulo, fontWeight = if (ag == agrupamento) FontWeight.Bold else FontWeight.Normal) },
                            leadingIcon = { RadioButton(selected = ag == agrupamento, onClick = null) },
                            onClick = {
                                menu = false
                                aoAgrupar(ag)
                            },
                        )
                    }
                }
            }
            // Na seleção o filtro espera: trocar de tela perderia os jogos marcados.
            if (podeFiltrar) BotaoDoHistorico("Filtrar", Icons.Outlined.FilterList, descricao = "Filtrar os jogos anteriores", destaque = !filtro.ehPadrao, aoTocar = aoFiltrar)
        }
        val estilo = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp, lineHeight = 17.sp)
        Text(filtro.resumo(), style = estilo, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text("Agrupado por: ${agrupamento.rotulo}", style = estilo, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary, maxLines = 1)
    }
}

/** O alto de um grupo: a tarja da modalidade ou, nos outros agrupamentos, a data ou o concurso. */
@Composable
private fun TituloDoGrupo(g: GrupoDeAnteriores) {
    if (g.modalidade != null) {
        TarjaModalidade(g.modalidade, Modifier.fillMaxWidth().padding(top = 6.dp), altura = 42.dp)
    } else {
        Text(
            g.titulo,
            style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 4.dp, top = 8.dp),
        )
    }
}

/**
 * Um concurso já apurado: o que o título do grupo ainda não disse (a modalidade, o dia e o número), quantas apostas e o
 * resultado; tocar abre as apostas. Segurar marca todas as apostas dele que podem ser jogadas de novo; na seleção, a caixa.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun CartaoDoConcursoAnterior(
    c: ConcursoAnterior,
    agrupamento: Agrupamento,
    hoje: LocalDate,
    abrir: (String) -> Unit,
    repeticoes: Map<String, Int>,
    podem: Set<String>,
    selecao: Set<String>?,
    aoSegurar: (List<String>) -> Unit,
    aoMarcar: (List<String>, marcar: Boolean) -> Unit,
) {
    val vibrar = LocalHapticFeedback.current
    val doConcurso = c.apostas.map { it.id }.filter { it in podem }
    var aberto by rememberSaveable { mutableStateOf(false) }
    val especial = Especiais.doConcurso(c.modalidade, c.concurso)
    val nome = "${c.modalidade.nome} ${c.concurso}"
    val dia = diaDoSorteio(c.sorteio, hoje)
    val apostas = textoDasApostas(c.apostas.size)
    val (titulo, detalhe) = when (agrupamento) {
        Agrupamento.DATA -> nome to apostas
        Agrupamento.MODALIDADE -> dia to "Concurso ${c.concurso} · $apostas"
        Agrupamento.CONCURSO -> c.modalidade.nome to "$dia · $apostas"
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().trazerAoAbrir(aberto),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClickLabel = if (aberto) "Fechar" else "Abrir",
                    onLongClickLabel = if (selecao == null && doConcurso.isNotEmpty()) "Selecionar" else null,
                    onLongClick = if (selecao == null && doConcurso.isNotEmpty()) {
                        {
                            vibrar.performHapticFeedback(HapticFeedbackType.LongPress)
                            aberto = true
                            aoSegurar(doConcurso)
                        }
                    } else {
                        null
                    },
                ) { aberto = !aberto }
                .padding(start = if (selecao != null && doConcurso.isNotEmpty()) 0.dp else 12.dp, end = 10.dp, top = 11.dp, bottom = 11.dp),
        ) {
            if (selecao != null && doConcurso.isNotEmpty()) {
                val quantas = doConcurso.count { it in selecao }
                TriStateCheckbox(
                    state = when (quantas) {
                        0 -> ToggleableState.Off
                        doConcurso.size -> ToggleableState.On
                        else -> ToggleableState.Indeterminate
                    },
                    onClick = { aoMarcar(doConcurso, quantas < doConcurso.size) },
                    modifier = Modifier.semantics { contentDescription = "Selecionar: $nome" },
                )
            }
            // No grupo da modalidade, a tarja em cima já diz qual é.
            if (agrupamento != Agrupamento.MODALIDADE) {
                SeloModalidade(c.modalidade, tamanho = 40.dp)
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (especial != null) NomeDoEspecial(especial.nome)
                // Com a letra grande, a etiqueta desce para a linha de baixo.
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        titulo,
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp, lineHeight = 21.sp),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.CenterVertically),
                    )
                    EtiquetaSituacao(etiquetaDoConcurso(c, hoje), Modifier.align(Alignment.CenterVertically))
                }
                Text(
                    detalhe,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                if (aberto) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                contentDescription = (if (aberto) "Fechar: " else "Abrir: ") + nome,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(26.dp),
            )
        }
        if (aberto) {
            c.apostas.forEach { a ->
                HorizontalDivider(Modifier.padding(horizontal = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)
                val pode = a.id in podem
                LinhaDoJogoAnterior(
                    a, hoje,
                    comEtiqueta = c.apostas.size > 1,
                    concursos = repeticoes[a.id],
                    podeSelecionar = pode,
                    selecionada = selecao?.let { a.id in it },
                    aoTocar = {
                        when {
                            selecao == null -> abrir("aposta/${a.id}")
                            pode -> aoMarcar(listOf(a.id), a.id !in selecao)
                        }
                    },
                    aoSegurar = if (pode && selecao == null) ({ aoSegurar(listOf(a.id)) }) else null,
                )
            }
        }
    }
}

/**
 * Uma aposta já apurada: o número, a situação (sozinha no concurso, ela já está no alto), o jogo em bolas e os acertos; tocar
 * abre a página dela. Segurar abre a seleção ([aoSegurar]); nela ([selecionada] não nulo), a caixa, e tocar marca ou desmarca.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun LinhaDoJogoAnterior(
    a: Aposta,
    hoje: LocalDate,
    comEtiqueta: Boolean,
    concursos: Int?,
    podeSelecionar: Boolean,
    selecionada: Boolean?,
    aoTocar: () -> Unit,
    aoSegurar: (() -> Unit)?,
) {
    val vibrar = LocalHapticFeedback.current
    Column(
        Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = aoTocar,
                onLongClick = aoSegurar?.let { s ->
                    {
                        vibrar.performHapticFeedback(HapticFeedbackType.LongPress)
                        s()
                    }
                },
                onLongClickLabel = if (aoSegurar != null) "Selecionar" else null,
            )
            .padding(start = 14.dp, end = 10.dp, top = 11.dp, bottom = 13.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (selecionada != null && podeSelecionar) {
                Checkbox(
                    checked = selecionada,
                    onCheckedChange = { aoTocar() },
                    modifier = Modifier.semantics { contentDescription = "Selecionar: ${tituloDaAposta(a)}" },
                )
            }
            Text(tituloDaAposta(a), style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp, lineHeight = 21.sp), fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.width(8.dp))
            if (comEtiqueta) EtiquetaSituacao(etiquetaDaAposta(a, hoje))
            Spacer(Modifier.weight(1f))
            if (selecionada == null) {
                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
            }
        }
        DezenasDoJogo(a.modalidade, a.numeros, a.trevos, a.extra, a.palpitesLoteca, a.bilheteFederal, vazio = true, apuracao = a.apuracao)
        // Os acertos e, à direita, em quantos concursos o jogo já foi feito (com a letra grande, desce para a linha de baixo).
        FlowRow(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth().padding(end = 4.dp)) {
            val estilo = MaterialTheme.typography.bodyMedium
            Text(
                a.apuracao?.acertos?.takeIf { it.isNotBlank() }?.let { "Acertos: $it" }.orEmpty(),
                style = estilo,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (concursos != null) {
                // Repetido, em destaque.
                val cor = if (concursos > 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Repeat, contentDescription = null, tint = cor, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(textoDasRepeticoes(concursos), style = estilo, fontWeight = if (concursos > 1) FontWeight.Bold else FontWeight.Normal, color = cor)
                }
            }
        }
    }
}

/** Um botão do Painel que abre uma lista de jogos ("Jogos em andamento", "Jogos anteriores"), com quantos são. */
@Composable
internal fun BotaoDosJogos(titulo: String, icone: ImageVector, cor: Color, quantos: Int, modifier: Modifier = Modifier, aoTocar: () -> Unit) {
    Card(
        onClick = aoTocar,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.heightIn(min = 52.dp).padding(start = 16.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
        ) {
            Box(Modifier.size(32.dp).background(cor.copy(alpha = 0.18f), CircleShape), contentAlignment = Alignment.Center) {
                Icon(icone, contentDescription = null, tint = cor, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(14.dp))
            Text(
                titulo,
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp, lineHeight = 21.sp),
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            Text(
                quantos.toString(),
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, lineHeight = 21.sp),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(4.dp))
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
        }
    }
}
