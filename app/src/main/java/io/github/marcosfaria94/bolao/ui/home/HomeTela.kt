package io.github.marcosfaria94.bolao.ui.home

import io.github.marcosfaria94.bolao.ui.comum.VoltarAoTopo
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import io.github.marcosfaria94.bolao.ui.comum.FiltroHome
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.HistoryEdu
import androidx.compose.ui.platform.LocalContext
import io.github.marcosfaria94.bolao.bolao
import io.github.marcosfaria94.bolao.ui.comum.Compartilhar
import io.github.marcosfaria94.bolao.ui.comum.CoresEmblema
import io.github.marcosfaria94.bolao.ui.comum.EmblemaIcone
import io.github.marcosfaria94.bolao.ui.tema.CoresAlerta
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.marcosfaria94.bolao.data.Estado
import io.github.marcosfaria94.bolao.data.Operacoes
import io.github.marcosfaria94.bolao.data.TipoLancamento
import io.github.marcosfaria94.bolao.domain.Dinheiro
import io.github.marcosfaria94.bolao.domain.Calendario
import io.github.marcosfaria94.bolao.domain.Datas
import io.github.marcosfaria94.bolao.ui.comum.Desenhos
import io.github.marcosfaria94.bolao.ui.comum.EmblemaDesenho
import io.github.marcosfaria94.bolao.ui.comum.PaddingTela
import io.github.marcosfaria94.bolao.ui.comum.Indicador
import io.github.marcosfaria94.bolao.ui.comum.Quadro
import io.github.marcosfaria94.bolao.ui.comum.QuadroSaldo
import io.github.marcosfaria94.bolao.ui.comum.TextoQueCabe
import io.github.marcosfaria94.bolao.ui.comum.pulsando
import io.github.marcosfaria94.bolao.ui.comum.valorComSinal
import io.github.marcosfaria94.bolao.ui.tema.corEntrada
import io.github.marcosfaria94.bolao.ui.comum.itensDoHistorico
import io.github.marcosfaria94.bolao.ui.comum.movimentosDoHistorico
import java.time.LocalDate
import java.time.YearMonth

/** Espaço entre os blocos da Home (o Histórico, embaixo, é uma lista contínua). */
private val ESPACO = 14.dp

/**
 * Home: o saldo (com o provisionado e o extra à direita), os atalhos de Aporte, Rateio e Extrato, o
 * "Ver termos do grupo" (desde a 0.23, só no bolão formal), a próxima aposta (o "Apostar" pulsa no
 * dia de aposta) e o Histórico de tudo o que entrou e saiu,
 * com o resumo do filtro e o "Filtrar". O ícone do Painel de Jogos (com as pendências) fica na barra de cima. No modo
 * individual: só o saldo (que começa em zero e cai a cada aposta) e o Histórico das apostas e dos
 * prêmios.
 *
 * O [filtro] fica na raiz do app (a tela "Filtrar" muda ele); ele volta ao padrão sozinho ao trocar
 * de tela, menos no Painel de Jogos e nos Comprovantes. [visita] muda a cada vez que se vai para outra aba: aí a
 * rolagem recomeça.
 */
@Composable
fun HomeTela(
    estado: Estado,
    visita: Int,
    filtro: FiltroHome,
    abrir: (String) -> Unit,
    apostar: () -> Unit,
    paraOTopo: Int = 0,
) {
    val hoje = LocalDate.now()
    val provisao = Operacoes.provisao(estado, hoje)
    val saldo = Operacoes.saldo(estado)
    val individual = estado.individual
    // O termo só existe no bolão formal (o informal e o individual não têm).
    val comTermo = estado.enviaAoGrupo
    val rolagem = rememberSaveable(visita, saver = LazyListState.Saver, key = "rolagem-$visita") { LazyListState() }
    // Tocar em "Home" na barra de baixo, já na Home: a lista volta ao começo.
    VoltarAoTopo(rolagem, paraOTopo)
    val movimentos = movimentosDoHistorico(estado, filtro)
    // Os dias fechados do Histórico (desde a 0.38; tocar na data): "2026-11-17"... Todos começam abertos.
    var diasFechados by rememberSaveable { mutableStateOf(setOf<String>()) }
    // Filtro mudado (na tela "Filtrar"): a lista volta para o começo do Histórico.
    var filtroVisto by rememberSaveable(visita, key = "filtro-visto-$visita") { mutableStateOf(filtro.resumo()) }
    LaunchedEffect(filtro) {
        if (filtro.resumo() != filtroVisto) {
            filtroVisto = filtro.resumo()
            val titulo = when {
                individual -> 2
                comTermo -> 4
                else -> 3
            }
            if (rolagem.firstVisibleItemIndex > titulo) rolagem.scrollToItem(titulo)
        }
    }

    LazyColumn(state = rolagem, contentPadding = PaddingTela, modifier = Modifier.fillMaxSize()) {
        if (individual) {
            item(key = "saldo") { QuadroSaldoIndividual(estado, Modifier.padding(top = 8.dp, bottom = ESPACO)) }
            // A próxima aposta também no modo individual (desde a 0.22), pelo calendário dos Parâmetros.
            item(key = "proxima") {
                CartaoProximaAposta(hoje, Operacoes.apostaFeitaEm(estado, hoje), estado.parametros.dias, Modifier.padding(bottom = ESPACO), aoApostar = apostar)
            }
        } else {
            item(key = "saldo") {
                // Tocar no quadro gera o "Saldo atual".
                QuadroSaldo(saldo, provisao.provisionado, Modifier.padding(top = 8.dp, bottom = ESPACO), aoTocar = { abrir("saldo") })
            }
            item(key = "atalhos") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().padding(bottom = ESPACO)) {
                    Bloco("Aporte", Desenhos.Cofrinho, Modifier.weight(1f)) { abrir("aporte") }
                    Bloco("Rateio", Desenhos.Moedas, Modifier.weight(1f)) { abrir("rateio") }
                    Bloco("Extrato", Desenhos.Extrato, Modifier.weight(1f)) { abrir("extrato") }
                }
            }
            if (comTermo) {
                item(key = "termo") { CartaoDoTermo(estado, Modifier.padding(bottom = ESPACO), abrir = abrir) }
            }
            item(key = "proxima") {
                CartaoProximaAposta(hoje, Operacoes.apostaFeitaEm(estado, hoje), estado.parametros.dias, Modifier.padding(bottom = ESPACO), aoApostar = apostar)
            }
        }
        item(key = "titulo-historico") {
            // "Histórico", o que o filtro mostra (à esquerda do botão) e o "Filtrar".
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    "Histórico",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 19.sp, lineHeight = 24.sp),
                    maxLines = 1,
                    softWrap = false,
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    filtro.resumo(),
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 14.sp, lineHeight = 17.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                BotaoDoHistorico("Filtrar", Icons.Outlined.FilterList, descricao = "Filtrar o histórico", destaque = !filtro.ehPadrao(hoje)) {
                    abrir("filtro")
                }
            }
        }
        itensDoHistorico(
            estado,
            movimentos,
            hoje,
            vazio = if (filtro.ehPadrao(hoje)) "Nada registrado em ${Datas.mesAnoCurto(YearMonth.from(hoje))}." else "Nada encontrado com este filtro.",
            abrir = abrir,
            // Desde a 0.38: tocar na data fecha (e abre) os itens do dia; todos começam abertos, sem seta (pedido do usuário).
            fechados = diasFechados.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.toSet(),
            aoTocarNoDia = { d -> val k = d.toString(); diasFechados = if (k in diasFechados) diasFechados - k else diasFechados + k },
        )
    }
}

/** O "Filtrar" da linha do Histórico (e, desde a 0.48, os botões dos jogos anteriores). [destaque]: o filtro está fora do padrão (o botão fica preenchido). */
@Composable
internal fun BotaoDoHistorico(
    rotulo: String,
    icone: ImageVector,
    descricao: String,
    destaque: Boolean,
    aoTocar: () -> Unit,
) {
    val conteudo: @Composable RowScope.() -> Unit = {
        Icon(icone, contentDescription = descricao, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text(rotulo, style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false)
    }
    val recheio = PaddingValues(start = 10.dp, end = 12.dp, top = 6.dp, bottom = 6.dp)
    if (destaque) {
        Button(onClick = aoTocar, contentPadding = recheio, modifier = Modifier.height(36.dp), content = conteudo)
    } else {
        OutlinedButton(
            onClick = aoTocar,
            contentPadding = recheio,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
            modifier = Modifier.height(36.dp),
            content = conteudo,
        )
    }
}

/**
 * Saldo do modo individual: começa em zero, cai a cada aposta e sobe com os prêmios. Negativo (em
 * vermelho) quer dizer que se gastou mais do que se ganhou; embaixo, o gasto e os prêmios.
 */
@Composable
private fun QuadroSaldoIndividual(estado: Estado, modifier: Modifier) {
    val saldo = Operacoes.saldo(estado)
    val gasto = -estado.lancamentos.filter { it.tipo == TipoLancamento.APOSTA }.sumOf { it.valor }
    val premios = estado.lancamentos.filter { it.tipo == TipoLancamento.PREMIO }.sumOf { it.valor }
    val cor = when {
        saldo < 0 -> MaterialTheme.colorScheme.error
        saldo > 0 -> corEntrada()
        else -> MaterialTheme.colorScheme.onSurface
    }
    Quadro(modifier) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
            Text("Saldo", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextoQueCabe(
                valorComSinal(saldo).removePrefix("+ ").let { if (saldo == 0L) Dinheiro.rs(0) else it },
                MaterialTheme.typography.displayMedium,
                cor = cor,
                peso = FontWeight.Bold,
                menor = 22.sp,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth()) {
                Indicador("Gasto em apostas", Dinheiro.rs(gasto), Modifier.weight(1f), alinharNoFim = false)
                Indicador("Prêmios", Dinheiro.rs(premios))
            }
        }
    }
}

/** Atalho da Home (Aporte, Rateio, Extrato): o desenho no círculo neutro e o nome. */
@Composable
private fun Bloco(rotulo: String, desenho: ImageVector, modifier: Modifier, aoTocar: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = modifier.aspectRatio(1.05f).clickable(onClick = aoTocar),
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                EmblemaDesenho(desenho, tamanho = 54.dp)
                Spacer(Modifier.height(8.dp))
                Text(rotulo, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

/** O texto do botão do termo na Home (desde a 0.23). */
const val VER_TERMOS_DO_GRUPO = "Ver termos do grupo"

/**
 * "Ver termos do grupo" (desde a 0.23, entre os atalhos e a próxima aposta): abre o termo assinado
 * (sem ele, o sem assinaturas) no visualizador do celular. Sem nenhum dos dois anexado, mostra "Falta
 * anexar" e abre Ajustes > Termo, onde se anexa.
 */
@Composable
private fun CartaoDoTermo(estado: Estado, modifier: Modifier, abrir: (String) -> Unit) {
    val ctx = LocalContext.current
    val arquivo = estado.termo ?: estado.termoSemAssinatura
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = modifier.fillMaxWidth().clickable {
            if (arquivo != null) Compartilhar.abrir(ctx, ctx.bolao.repo.arquivo(arquivo), arquivo.mime) else abrir("ajustes/termo")
        },
    ) {
        Row(Modifier.padding(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            EmblemaIcone(Icons.Outlined.HistoryEdu, CoresEmblema.EXTRATO, 38.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(VER_TERMOS_DO_GRUPO, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                // Embaixo do nome (com a letra grande, ao lado ele quebrava o nome em duas linhas).
                if (arquivo == null) {
                    Text("Falta anexar", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = CoresAlerta.texto(), maxLines = 1)
                }
            }
            Spacer(Modifier.width(4.dp))
            Icon(
                Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/** O que a Home mostra na "Próxima aposta" quando o calendário não tem dia nenhum (Parâmetros). */
const val SEM_DIA_DEFINIDO = "Sem dia definido"

/** "Hoje", "Amanhã", a data... ou "Sem dia definido": o texto da "Próxima aposta" da Home. */
fun textoDaProximaAposta(hoje: LocalDate, apostaDeHojeFeita: Boolean, dias: List<Int>): String {
    val ehHoje = Calendario.ehDiaProgramado(hoje, dias) && !apostaDeHojeFeita
    val dia = if (ehHoje) hoje else Calendario.diaDepoisDe(hoje, dias)
    return dia?.let { Datas.relativa(it, hoje) } ?: SEM_DIA_DEFINIDO
}

/**
 * "Próxima aposta: Hoje" e o "Apostar", que abre os Jogos (lá fica o volante de cada modalidade).
 * No dia de aposta, enquanto a aposta do dia não foi registrada, o "Apostar" pulsa para chamar a atenção.
 * Os dias vêm do calendário de apostas da sessão ([dias], dos Parâmetros); sem nenhum, "Sem dia definido".
 */
@Composable
private fun CartaoProximaAposta(hoje: LocalDate, apostaDeHojeFeita: Boolean, dias: List<Int>, modifier: Modifier, aoApostar: () -> Unit) {
    val ehHoje = Calendario.ehDiaProgramado(hoje, dias) && !apostaDeHojeFeita
    val texto = textoDaProximaAposta(hoje, apostaDeHojeFeita, dias)
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Próxima aposta", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(2.dp))
                TextoQueCabe(texto, MaterialTheme.typography.headlineSmall, peso = FontWeight.Bold, menor = 15.sp, modifier = Modifier.fillMaxWidth())
            }
            Button(
                onClick = aoApostar,
                contentPadding = PaddingValues(horizontal = 26.dp, vertical = 14.dp),
                modifier = Modifier.pulsando(ehHoje, MaterialTheme.colorScheme.primary),
            ) { Text("Apostar", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        }
    }
}
