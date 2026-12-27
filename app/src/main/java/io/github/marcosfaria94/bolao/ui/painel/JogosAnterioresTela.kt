package io.github.marcosfaria94.bolao.ui.painel

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.marcosfaria94.bolao.data.Aposta
import io.github.marcosfaria94.bolao.data.Estado
import io.github.marcosfaria94.bolao.domain.Datas
import io.github.marcosfaria94.bolao.domain.Especiais
import io.github.marcosfaria94.bolao.domain.Modalidade
import io.github.marcosfaria94.bolao.ui.aposta.Situacao
import io.github.marcosfaria94.bolao.ui.aposta.premiada
import io.github.marcosfaria94.bolao.ui.aposta.situacaoDe
import io.github.marcosfaria94.bolao.ui.aposta.tituloDaAposta
import io.github.marcosfaria94.bolao.ui.comum.Etiqueta
import io.github.marcosfaria94.bolao.ui.comum.EtiquetaSituacao
import io.github.marcosfaria94.bolao.ui.comum.SeloModalidade
import io.github.marcosfaria94.bolao.ui.comum.TomEtiqueta
import io.github.marcosfaria94.bolao.ui.comum.etiquetaDaAposta
import io.github.marcosfaria94.bolao.ui.comum.trazerAoAbrir
import io.github.marcosfaria94.bolao.ui.tema.corAguardando
import java.time.LocalDate
import java.time.YearMonth

/** O endereço da tela dos jogos anteriores (desde a 0.47, o botão "Jogos anteriores" do Painel de Jogos). */
const val ROTA_ANTERIORES = "jogos-anteriores"

/** O título da tela e do botão. */
const val TITULO_ANTERIORES = "Jogos anteriores"

/** As opções que já vêm escolhidas em cada linha do filtro (pedido do usuário). */
const val TODAS_MODALIDADES = "Todas modalidades"
const val TODO_PERIODO = "Todo período"

/** O resultado no filtro dos jogos anteriores. */
enum class ResultadoDoJogo(val rotulo: String) {
    TODOS("Todo resultado"),
    PREMIADO("Premiado"),
    NAO_PREMIADO("Não premiado"),
}

const val SEM_ANTERIORES = "Nenhum jogo anterior. Os jogos vêm para cá depois do sorteio."
const val NENHUM_NO_FILTRO = "Nenhum jogo com essas opções."

/**
 * O filtro dos jogos anteriores: a modalidade (null = todas), o mês do sorteio (null = todo o período) e o resultado. A tela
 * começa sempre com tudo ([FiltroDosAnteriores] sem nada); ele só dura enquanto a tela está aberta.
 */
data class FiltroDosAnteriores(
    val modalidade: Modalidade? = null,
    val mes: YearMonth? = null,
    val resultado: ResultadoDoJogo = ResultadoDoJogo.TODOS,
) : java.io.Serializable

/** Um concurso já sorteado com as apostas dele (as que passaram pelo filtro). */
data class ConcursoAnterior(val modalidade: Modalidade, val concurso: Int, val sorteio: LocalDate?, val apostas: List<Aposta>)

/** As apostas registradas que já saíram do Painel de Jogos: o sorteio passou ou o resultado já chegou. */
fun jogosAnteriores(e: Estado, hoje: LocalDate): List<Aposta> =
    e.apostas.filter { it.registrada && situacaoDe(it, hoje) != Situacao.AGUARDANDO }

/** O mês do jogo no filtro do período: o do sorteio (sem ele, o do dia da aposta). */
fun mesDoJogo(a: Aposta): YearMonth = YearMonth.from(a.dataSorteio ?: a.dataAposta)

/** Os [jogos] que o filtro [f] mostra. "Não premiado" só traz os já apurados: os em apuração ainda podem ganhar. */
fun anterioresDoFiltro(jogos: List<Aposta>, f: FiltroDosAnteriores, hoje: LocalDate): List<Aposta> = jogos.filter { a ->
    val s = situacaoDe(a, hoje)
    (f.modalidade == null || a.modalidade == f.modalidade) &&
        (f.mes == null || mesDoJogo(a) == f.mes) &&
        when (f.resultado) {
            ResultadoDoJogo.TODOS -> true
            ResultadoDoJogo.PREMIADO -> premiada(s)
            ResultadoDoJogo.NAO_PREMIADO -> s == Situacao.NAO_PREMIADA
        }
}

/** Os [jogos] por concurso, o sorteio mais recente primeiro. */
fun concursosAnteriores(jogos: List<Aposta>): List<ConcursoAnterior> =
    jogos.groupBy { it.modalidade to it.concurso }
        .map { (k, lista) -> ConcursoAnterior(k.first, k.second, lista.firstNotNullOfOrNull { it.dataSorteio }, lista.sortedWith(compareBy({ it.dataAposta }, { it.criadaEm }, { it.numero }))) }
        .sortedWith(compareByDescending<ConcursoAnterior> { it.sorteio ?: LocalDate.MIN }.thenBy { it.modalidade.ordinal }.thenByDescending { it.concurso })

/** A etiqueta do concurso fechado: "2 premiadas" se alguma ganhou; senão, a que ainda pede atenção; por fim, "Não premiada". */
fun etiquetaDoConcurso(c: ConcursoAnterior, hoje: LocalDate): Etiqueta {
    val ganhou = c.apostas.count { premiada(situacaoDe(it, hoje)) }
    if (ganhou > 0) return Etiqueta(if (c.apostas.size == 1) "Premiada" else if (ganhou == 1) "1 premiada" else "$ganhou premiadas", TomEtiqueta.OURO)
    val todas = c.apostas.map { etiquetaDaAposta(it, hoje) }
    return todas.firstOrNull { it.tom != TomEtiqueta.NEUTRO } ?: todas.first()
}

/**
 * Os jogos anteriores (desde a 0.47, pedido do usuário: "crie no painel o botão Jogos anteriores"): no alto, o filtro em três
 * linhas (a modalidade, o período e o resultado), que já vem com "Todas modalidades", "Todo período" e "Todo resultado";
 * embaixo, os concursos já sorteados, o mais recente primeiro. Como no Painel, cada concurso começa fechado e abre tocando
 * nele: as apostas, com os acertos cheios e os erros só no contorno. O valor do prêmio continua só na página da aposta.
 */
@Composable
fun JogosAnterioresTela(estado: Estado, abrir: (String) -> Unit) {
    val hoje = LocalDate.now()
    var filtro by rememberSaveable { mutableStateOf(FiltroDosAnteriores()) }
    val jogos = jogosAnteriores(estado, hoje)
    if (jogos.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Outlined.History, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(40.dp))
                Text(SEM_ANTERIORES, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
        }
        return
    }
    val visiveis = anterioresDoFiltro(jogos, filtro, hoje)
    val concursos = concursosAnteriores(visiveis)
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(top = 4.dp, bottom = 2.dp)) {
            LinhaDoFiltro(
                listOf<Modalidade?>(null) + jogos.map { it.modalidade }.distinct().sortedBy { it.ordinal },
                filtro.modalidade, { it?.nome ?: TODAS_MODALIDADES },
            ) { filtro = filtro.copy(modalidade = it) }
            LinhaDoFiltro(
                listOf<YearMonth?>(null) + jogos.map(::mesDoJogo).distinct().sortedDescending(),
                filtro.mes, { it?.let(Datas::mesAnoCurto) ?: TODO_PERIODO },
            ) { filtro = filtro.copy(mes = it) }
            LinhaDoFiltro(ResultadoDoJogo.entries, filtro.resultado, { it.rotulo }) { filtro = filtro.copy(resultado = it) }
        }
        Text(
            contadorDeJogos(visiveis.size),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 20.dp, top = 4.dp, bottom = 6.dp),
        )
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (concursos.isEmpty()) {
                item(key = "nenhum") {
                    Text(NENHUM_NO_FILTRO, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(4.dp))
                }
            }
            items(concursos, key = { "${it.modalidade}:${it.concurso}" }) { c -> CartaoDoConcursoAnterior(c, hoje, abrir) }
        }
    }
}

/** Uma linha do filtro: as [opcoes] lado a lado (rola para os lados quando não cabem), uma escolhida de cada vez. */
@Composable
private fun <T> LinhaDoFiltro(opcoes: List<T>, escolhida: T, rotulo: (T) -> String, aoEscolher: (T) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        opcoes.forEach { o ->
            FilterChip(
                selected = o == escolhida,
                onClick = { aoEscolher(o) },
                label = { Text(rotulo(o), maxLines = 1, softWrap = false) },
                // A escolhida na cor de destaque do Painel (a cor padrão some no azul-marinho).
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        }
    }
}

/** Um concurso já sorteado: a modalidade e o número, quantas apostas, o dia do sorteio e o resultado; tocar abre as apostas. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CartaoDoConcursoAnterior(c: ConcursoAnterior, hoje: LocalDate, abrir: (String) -> Unit) {
    var aberto by rememberSaveable { mutableStateOf(false) }
    val especial = Especiais.doConcurso(c.modalidade, c.concurso)
    val nome = "${c.modalidade.nome} ${c.concurso}"
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().trazerAoAbrir(aberto),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = if (aberto) "Fechar" else "Abrir") { aberto = !aberto }
                .padding(start = 12.dp, end = 10.dp, top = 11.dp, bottom = 11.dp),
        ) {
            SeloModalidade(c.modalidade, tamanho = 40.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (especial != null) NomeDoEspecial(especial.nome)
                // Com a letra grande, a etiqueta desce para a linha de baixo.
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        nome,
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp, lineHeight = 21.sp),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.CenterVertically),
                    )
                    EtiquetaSituacao(etiquetaDoConcurso(c, hoje), Modifier.align(Alignment.CenterVertically))
                }
                Text(
                    listOfNotNull(c.sorteio?.let { Datas.relativa(it, hoje) }, textoDasApostas(c.apostas.size)).joinToString(" · "),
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
                LinhaDoJogoAnterior(a, hoje, comEtiqueta = c.apostas.size > 1) { abrir("aposta/${a.id}") }
            }
        }
    }
}

/** Uma aposta já sorteada: o número, a situação (sozinha no concurso, ela já está no alto), o jogo em bolas e os acertos; tocar abre a página dela. */
@Composable
private fun LinhaDoJogoAnterior(a: Aposta, hoje: LocalDate, comEtiqueta: Boolean, aoTocar: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clickable(onClick = aoTocar).padding(start = 14.dp, end = 10.dp, top = 11.dp, bottom = 13.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tituloDaAposta(a), style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp, lineHeight = 21.sp), fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.width(8.dp))
            if (comEtiqueta) EtiquetaSituacao(etiquetaDaAposta(a, hoje))
            Spacer(Modifier.weight(1f))
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
        }
        DezenasDoJogo(a.modalidade, a.numeros, a.trevos, a.extra, a.palpitesLoteca, a.bilheteFederal, vazio = true, apuracao = a.apuracao)
        a.apuracao?.acertos?.takeIf { it.isNotBlank() }?.let {
            Text("Acertos: $it", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** O botão "Jogos anteriores" do Painel, depois dos favoritos: como os outros dois, com quantos jogos são. */
@Composable
internal fun BotaoDosAnteriores(quantos: Int, modifier: Modifier = Modifier, aoTocar: () -> Unit) {
    val cor = corAguardando()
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
                Icon(Icons.Outlined.History, contentDescription = null, tint = cor, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(14.dp))
            Text(
                TITULO_ANTERIORES,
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
