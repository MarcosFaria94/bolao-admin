package io.github.marcosfaria94.bolao.ui.caixa

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.marcosfaria94.bolao.data.Estado
import io.github.marcosfaria94.bolao.domain.Dinheiro
import io.github.marcosfaria94.bolao.domain.Efetivacao
import io.github.marcosfaria94.bolao.domain.Efetivacao.Situacao
import io.github.marcosfaria94.bolao.bolao
import io.github.marcosfaria94.bolao.data.Operacoes
import io.github.marcosfaria94.bolao.ui.comum.Icones
import io.github.marcosfaria94.bolao.ui.painel.MarcarEFiltrar
import io.github.marcosfaria94.bolao.ui.painel.RodapeDaSelecao
import io.github.marcosfaria94.bolao.ui.painel.contadorDeApostas
import io.github.marcosfaria94.bolao.ui.comum.SeloModalidade
import io.github.marcosfaria94.bolao.ui.comum.confirmarApostas
import androidx.compose.ui.platform.LocalContext
import io.github.marcosfaria94.bolao.ui.tema.AzulMarinho
import io.github.marcosfaria94.bolao.ui.tema.Dourado
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * O título da área e, desde a 0.45, o item do menu do app na Loteria ([MenuDaLoteria]); da 0.42 à 0.44, o botão flutuante da
 * prancheta na página (até a 0.41, o "Transcrever em lote" da barra de cima).
 */
const val EFETIVAR_APOSTAS = "Efetivar apostas"

/** O botão da área (desde a 0.45, pedido do usuário: só o verbo, com o contador ao lado; até a 0.44, "Efetivar 3 apostas · R$ 7,50"). */
const val EFETIVAR = "Efetivar"

/** A chave que marca e desmarca todas (desde a 0.45; até a 0.44, os botões "Tudo" e "Nenhuma"). */
const val MARCAR_TODAS = "Todas"

const val FECHAR_EFETIVAR = "Fechar a área de efetivar"
const val VERIFICAR_SESSAO = "Verificar a sessão de novo"
const val ENTRAR_NO_SITE = "Entrar no site"

/** O nome da caixa de marcar de cada aposta: "Marcar Aposta Nº3 (Mega-Sena 2950)". */
fun nomeDaMarca(l: Efetivacao.Linha): String = "Marcar ${l.item.titulo} (${l.modalidade.nome} ${l.concurso})"

/**
 * A área "Efetivar apostas" (desde a 0.42): a tela inteira por cima da Caixa.
 * - **Em cima**, a sessão do site (verificada ao abrir; com a conta fechada, o "Entrar no site" fecha a área para entrar);
 * - **o meio**, as apostas que esperam o site, separadas por modalidade e concurso, cada uma com a caixa de marcar e a
 *   situação (não efetivada, na fila, indo, no carrinho, não foi). As não efetivadas vêm marcadas; as do carrinho
 *   podem ser marcadas de novo (para quando saíram do carrinho do site). Desde a 0.45, no alto, a chave "Todas" e o filtro
 *   das modalidades (como nos Rascunhos);
 * - **embaixo**, quantas estão marcadas e o preço, e o "Efetivar" (antes de tudo o app confere a sessão de novo). Desde a 0.45
 *   a área abre pelo menu do app ("Efetivar apostas") e, com o parâmetro "Efetivação rápida", já começa com todas.
 * Durante o lote a área não fecha (o site está sendo usado) e a situação de cada aposta muda na hora.
 */
@Composable
fun AreaDeEfetivar(estado: Estado, navegador: NavegadorDaCaixa, aoFechar: () -> Unit) {
    val ctx = LocalContext.current
    val escopo = rememberCoroutineScope()
    // O fim do último lote (desde a 0.44): quantas foram (e já ficaram confirmadas) e quantas não foram.
    var fim by remember { mutableStateOf<FimDoLote?>(null) }
    val lista = remember(estado) { Efetivacao.lista(estado, LocalDate.now()) }
    var escolhidas by remember { mutableStateOf(Efetivacao.preSelecionadas(lista, navegador.transcritas, navegador.situacoes)) }
    // O filtro das modalidades (desde a 0.45, como nos Rascunhos): null = todas.
    var filtro by remember { mutableStateOf<io.github.marcosfaria94.bolao.domain.Modalidade?>(null) }
    var rodou by remember { mutableStateOf(false) }
    val rodando = navegador.efetivando
    LaunchedEffect(Unit) { navegador.verificarSessao() }
    // No fim do lote: as que foram para o carrinho saem da marcação (as que não foram continuam marcadas).
    LaunchedEffect(rodando) {
        if (!rodando && rodou) escolhidas = escolhidas.filter { navegador.situacoes[it] != Situacao.NoCarrinho }.toSet()
    }
    fun situacao(l: Efetivacao.Linha) = Efetivacao.situacao(l, navegador.transcritas, navegador.situacoes)
    val naoNoCarrinho = lista.filter { situacao(it) != Situacao.NoCarrinho }.map { it.chave }.toSet()
    val visiveis = if (filtro == null) lista else lista.filter { it.modalidade == filtro }
    val modalidades = lista.map { it.modalidade }.distinct().sortedBy { it.ordinal }
    val marcadas = visiveis.filter { it.chave in escolhidas }
    fun comecar(linhas: List<Efetivacao.Linha>) {
        if (linhas.isEmpty() || navegador.efetivando) return
        rodou = true
        fim = null
        escopo.launch {
            navegador.efetivar(linhas)
            fim = depoisDoLote(ctx, linhas, navegador)
        }
    }
    // A "Efetivação rápida" (desde a 0.45, pedido do usuário: "bota todos jogos do carrinho de uma vez ao apertar o botão, sem
    // precisar selecionar e confirmar"): a área abre já mandando todas as que não estão no carrinho.
    LaunchedEffect(Unit) {
        if (navegador.efetivarJa) {
            navegador.efetivarJa = false
            comecar(lista.filter { it.chave in naoNoCarrinho })
        }
    }

    Dialog(
        onDismissRequest = { if (!rodando) aoFechar() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false, dismissOnClickOutside = false),
    ) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars).windowInsetsPadding(WindowInsets.navigationBars)) {
                Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 12.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = aoFechar, enabled = !rodando) { Icon(Icons.Outlined.Close, FECHAR_EFETIVAR) }
                    Text(EFETIVAR_APOSTAS, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                }
                FaixaDaSessao(
                    navegador.sessao,
                    rodando,
                    aoVerificar = { escopo.launch { navegador.verificarSessao() } },
                    aoEntrar = aoFechar,
                )
                if (lista.isEmpty()) {
                    if (rodou && !rodando) fim?.let { ResumoDoLote(it) }
                    Box(Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text("Nenhuma aposta esperando o site.", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    // Desde a 0.45 (pedido do usuário, "aplique essa mesma lógica em telas análogas"): a chave "Todas" e o filtro
                    // das modalidades no alto; o contador foi para o rodapé, ao lado do botão.
                    MarcarEFiltrar(
                        todos = visiveis.isNotEmpty() && visiveis.all { it.chave in escolhidas },
                        rotuloDaChave = MARCAR_TODAS,
                        habilitado = !rodando && visiveis.isNotEmpty(),
                        aoMarcarTodos = { sim ->
                            val chaves = visiveis.map { it.chave }.toSet()
                            escolhidas = if (sim) escolhidas + chaves else escolhidas - chaves
                        },
                        modalidades = modalidades,
                        filtro = filtro,
                        aoFiltrar = { filtro = it },
                    )
                    if (rodou && !rodando) fim?.let { ResumoDoLote(it) }
                    LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 12.dp)) {
                        Efetivacao.grupos(visiveis).forEach { g ->
                            item(key = "g:${g.modalidade}:${g.concurso}:${g.especial}") { CabecalhoDoGrupo(g) }
                            g.linhas.forEach { l ->
                                item(key = l.chave) {
                                    LinhaDeEfetivar(
                                        l,
                                        situacao(l),
                                        marcada = l.chave in escolhidas,
                                        habilitada = !rodando,
                                        aoMarcar = { escolhidas = if (l.chave in escolhidas) escolhidas - l.chave else escolhidas + l.chave },
                                    )
                                }
                            }
                        }
                    }
                }
                HorizontalDivider()
                val fechada = navegador.sessao == Efetivacao.Sessao.DESLOGADA
                val feitas = lista.count { navegador.situacoes[it.chave].let { s -> s != null && s != Situacao.NaFila && s != Situacao.Indo } && it.chave in escolhidas }
                RodapeDaSelecao(
                    quantos = if (rodando) "Efetivando ${(feitas + 1).coerceAtMost(marcadas.size.coerceAtLeast(1))} de ${marcadas.size.coerceAtLeast(1)}…" else contadorDeApostas(marcadas.size),
                    valor = Dinheiro.rs(marcadas.sumOf { it.valor }),
                    emCima = if (estado.individual) null else {
                        {
                            Text(
                                TEXTO_DO_PAGAMENTO,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 8.dp),
                            )
                        }
                    },
                ) {
                    Button(
                        onClick = { comecar(marcadas) },
                        enabled = marcadas.isNotEmpty() && !rodando && !fechada && navegador.sessao != Efetivacao.Sessao.VERIFICANDO,
                        colors = ButtonDefaults.buttonColors(containerColor = AzulMarinho, contentColor = Dourado),
                        contentPadding = PaddingValues(horizontal = 18.dp),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        if (rodando) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Dourado)
                        } else {
                            Icon(Icones.Prancheta, null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (fechada) ENTRAR_NO_SITE else EFETIVAR, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

/** A faixa da sessão do site, no alto da área: verde (aberta), vermelha (expirada), cinza (verificando ou sem saber). */
@Composable
private fun FaixaDaSessao(s: Efetivacao.Sessao, rodando: Boolean, aoVerificar: () -> Unit, aoEntrar: () -> Unit) {
    val (fundo, frente) = when (s) {
        Efetivacao.Sessao.LOGADA -> Color(0xFF1B5E20).copy(alpha = 0.14f) to Color(0xFF2E7D32)
        Efetivacao.Sessao.DESLOGADA -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(fundo)
            .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when (s) {
            Efetivacao.Sessao.VERIFICANDO -> CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            Efetivacao.Sessao.LOGADA -> Icon(Icons.Outlined.CheckCircle, null, tint = frente, modifier = Modifier.size(20.dp))
            Efetivacao.Sessao.DESLOGADA -> Icon(Icons.Outlined.ErrorOutline, null, tint = frente, modifier = Modifier.size(20.dp))
            Efetivacao.Sessao.DESCONHECIDA -> Icon(Icons.AutoMirrored.Outlined.HelpOutline, null, tint = frente, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(10.dp))
        Text(Efetivacao.textoDaSessao(s), style = MaterialTheme.typography.bodyMedium, color = if (s == Efetivacao.Sessao.DESLOGADA) frente else MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        if (s == Efetivacao.Sessao.DESLOGADA) {
            TextButton(onClick = aoEntrar) { Text(ENTRAR_NO_SITE, fontWeight = FontWeight.Bold) }
        }
        // Verificar de novo (também com a sessão expirada: depois de entrar, ou se a página enganou a verificação).
        if (s != Efetivacao.Sessao.VERIFICANDO && !rodando) {
            IconButton(onClick = aoVerificar) { Icon(Icons.Outlined.Refresh, VERIFICAR_SESSAO, modifier = Modifier.size(20.dp)) }
        }
    }
}

/**
 * O fim de um lote (desde a 0.44): quantas apostas foram para o carrinho, quantas delas o app confirmou e quantas não foram.
 * Desde a 0.45: quantas não puderam ser feitas porque o concurso já tinha fechado no site ([fechadas]) e quantas dessas
 * ganharam a cópia nos Rascunhos ([copiadas]; 0 com os rascunhos desligados: elas foram perdidas).
 */
data class FimDoLote(val foram: Int, val confirmadas: Int, val falharam: Int, val fechadas: Int = 0, val copiadas: Int = 0)

/**
 * Depois do lote (desde a 0.44, pedido do usuário: "extinga o botão Confirmar aposta, ele só passa a aparecer se a
 * efetivação falhar"): as apostas que entraram no carrinho do site já são confirmadas (o comprovante do bolão sai, como
 * no "Confirmar" de antes) e as que não foram guardam o porquê, que faz aparecer o "Confirmar" na página delas e nos
 * Comprovantes (para quem fez a aposta direto no site). Se a confirmação der erro, as do carrinho ficam com o porquê
 * também (e o "Confirmar" aparece para elas).
 */
private suspend fun depoisDoLote(ctx: android.content.Context, marcadas: List<Efetivacao.Linha>, navegador: NavegadorDaCaixa): FimDoLote {
    val repo = ctx.bolao.repo
    // O concurso fechou no site (desde a 0.45): essas apostas saem do app e a cópia do jogo vai para os Rascunhos.
    val fechadas = marcadas.filter { (navegador.situacoes[it.chave] as? Situacao.Falhou)?.proximoConcurso?.let { n -> n > 0 } == true }
    val foram = marcadas.filter { navegador.situacoes[it.chave] == Situacao.NoCarrinho }.flatMap { it.item.ids }
    val falhas = (marcadas - fechadas.toSet()).mapNotNull { l -> (navegador.situacoes[l.chave] as? Situacao.Falhou)?.let { l to it.mensagem } }
        .flatMap { (l, msg) -> l.item.ids.map { it to msg } }.toMap()
    val foramLinhas = marcadas.count { navegador.situacoes[it.chave] == Situacao.NoCarrinho }
    val falharamLinhas = (marcadas - fechadas.toSet()).count { navegador.situacoes[it.chave].let { s -> s is Situacao.Falhou || s == Situacao.NaoEnviada } }
    var confirmadas = 0
    var copiadas = 0
    runCatching { repo.atualizar { Operacoes.guardarEfetivacao(it, falhas, foram) } }
    if (fechadas.isNotEmpty()) {
        runCatching {
            repo.atualizar { e ->
                fechadas.fold(e) { x, l ->
                    val seguinte = (navegador.situacoes[l.chave] as? Situacao.Falhou)?.proximoConcurso ?: 0
                    val (y, copia) = Operacoes.concursoFechouNoSite(x, l.item.aposta, l.item.ids, seguinte, LocalDate.now(), System.currentTimeMillis())
                    if (copia != null) copiadas++
                    y
                }
            }
        }
        fechadas.forEach { navegador.situacoes.remove(it.chave) }
    }
    if (foram.isNotEmpty()) {
        try {
            confirmadas = confirmarApostas(ctx, foram, repo)
        } catch (t: Throwable) {
            val porque = "Foi para o carrinho, mas o app não conseguiu confirmar (${t.message}). Confirme aqui."
            runCatching { repo.atualizar { Operacoes.guardarEfetivacao(it, foram.associateWith { porque }, emptyList()) } }
        }
    }
    return FimDoLote(foramLinhas, confirmadas, falharamLinhas, fechadas.size, copiadas)
}

/** O lembrete do rodapé da área (desde a 0.44; até a 0.43, "Depois de pagar, confirme aqui na faixa do carrinho"). */
const val TEXTO_DO_PAGAMENTO = "O pagamento continua no site. A aposta que entra no carrinho já fica confirmada no app."

/** O resumo do fim do lote: "2 no carrinho (confirmadas no app) · 1 não foi: continua marcada para tentar de novo." */
fun textoDoFimDoLote(f: FimDoLote): String? {
    val fechadas = textoDasFechadas(f.fechadas, f.copiadas)
    if (f.foram == 0 && f.falharam == 0) return fechadas
    val partes = listOfNotNull(
        f.foram.takeIf { it > 0 }?.let { n ->
            "$n no carrinho" + when {
                f.confirmadas <= 0 -> ""
                f.confirmadas == 1 -> " (1 aposta confirmada no app)"
                else -> " (${f.confirmadas} apostas confirmadas no app)"
            }
        },
        f.falharam.takeIf { it > 0 }?.let { if (it == 1) "1 não foi" else "$it não foram" },
    )
    val fimDaFrase = when {
        f.falharam == 1 -> ": continua marcada para tentar de novo."
        f.falharam > 1 -> ": continuam marcadas para tentar de novo."
        else -> "."
    }
    return partes.joinToString(" · ") + fimDaFrase + (fechadas?.let { " $it" } ?: "")
}

/**
 * As apostas que não puderam ser feitas porque o concurso já tinha fechado no site (desde a 0.45, pedido do usuário):
 * "1 aposta não pôde ser feita: o concurso já fechou no site. Uma cópia foi para os Rascunhos, no próximo concurso, e o
 * valor voltou ao saldo." Com os rascunhos desligados ([copiadas] = 0), "...e ela foi perdida". null = nenhuma.
 */
fun textoDasFechadas(fechadas: Int, copiadas: Int): String? {
    if (fechadas <= 0) return null
    val uma = fechadas == 1
    val comeco = if (uma) "1 aposta não pôde ser feita: o concurso já fechou no site." else "$fechadas apostas não puderam ser feitas: o concurso já fechou no site."
    val fim = when {
        copiadas <= 0 -> if (uma) " Com os rascunhos desligados, ela foi perdida; o valor voltou ao saldo." else " Com os rascunhos desligados, elas foram perdidas; o valor voltou ao saldo."
        uma -> " Uma cópia foi para os Rascunhos, no próximo concurso, e o valor voltou ao saldo."
        else -> " As cópias foram para os Rascunhos, no próximo concurso, e o valor voltou ao saldo."
    }
    return comeco + fim
}

/** No fim do lote: quantas foram para o carrinho (e ficaram confirmadas) e quantas não. */
@Composable
private fun ResumoDoLote(f: FimDoLote) {
    val texto = textoDoFimDoLote(f) ?: return
    Text(
        texto,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
    )
}

/** O alto de cada grupo: o selo, a modalidade, o concurso e o dia do sorteio. */
@Composable
private fun CabecalhoDoGrupo(g: Efetivacao.Grupo) {
    Row(Modifier.fillMaxWidth().padding(start = 4.dp, top = 14.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        SeloModalidade(g.modalidade, tamanho = 24.dp)
        Spacer(Modifier.width(8.dp))
        Text(g.modalidade.nome, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(
            listOfNotNull(" · Concurso ${g.concurso}", " (especial)".takeIf { g.especial }, Efetivacao.dia(g.sorteio)?.let { " · $it" }).joinToString(""),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Uma aposta da área: a caixa de marcar, o título, o jogo e o preço, e a situação à direita (o porquê embaixo, se não foi). */
@Composable
private fun LinhaDeEfetivar(l: Efetivacao.Linha, s: Situacao, marcada: Boolean, habilitada: Boolean, aoMarcar: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (marcada) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
    ) {
        Column(
            Modifier
                .clickable(enabled = habilitada, role = Role.Checkbox, onClick = aoMarcar)
                .padding(start = 4.dp, end = 10.dp, top = 6.dp, bottom = 8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = marcada,
                    onCheckedChange = { aoMarcar() },
                    enabled = habilitada,
                    modifier = Modifier.semantics { contentDescription = nomeDaMarca(l) },
                )
                Column(Modifier.weight(1f)) {
                    Text(l.item.titulo, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                    Text(l.item.detalhe, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                    Text(Dinheiro.rs(l.valor), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.width(8.dp))
                EtiquetaDaSituacao(s)
            }
            if (s is Situacao.Falhou) {
                Text(
                    s.mensagem,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(start = 48.dp, top = 2.dp),
                )
            } else if (s == Situacao.NoCarrinho) {
                Text(
                    "Saiu do carrinho do site? Marque para mandar de novo.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 48.dp, top = 2.dp),
                )
            }
        }
    }
}

/** A etiqueta colorida da situação. */
@Composable
private fun EtiquetaDaSituacao(s: Situacao) {
    val verde = Color(0xFF2E7D32)
    val (cor, icone) = when (s) {
        Situacao.NaoEfetivada -> Color(0xFFB26A00) to Icons.Outlined.Schedule
        Situacao.NaFila -> MaterialTheme.colorScheme.onSurfaceVariant to Icons.Outlined.Schedule
        Situacao.Indo -> MaterialTheme.colorScheme.primary to null
        Situacao.NoCarrinho -> verde to Icons.Outlined.CheckCircle
        is Situacao.Falhou -> MaterialTheme.colorScheme.error to Icons.Outlined.ErrorOutline
        Situacao.NaoEnviada -> MaterialTheme.colorScheme.onSurfaceVariant to Icons.Outlined.ErrorOutline
    }
    Row(
        Modifier
            .clip(RoundedCornerShape(8.dp))
            .border(1.dp, cor.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
            .background(cor.copy(alpha = 0.10f))
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (icone != null) Icon(icone, null, tint = cor, modifier = Modifier.size(14.dp))
        else CircularProgressIndicator(Modifier.size(12.dp), strokeWidth = 1.5.dp, color = cor)
        Text(Efetivacao.etiqueta(s), style = MaterialTheme.typography.labelSmall, color = cor, fontWeight = FontWeight.SemiBold)
    }
}
