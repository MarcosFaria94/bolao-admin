package io.github.marcosfaria94.bolao.ui.caixa

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.marcosfaria94.bolao.data.Estado
import io.github.marcosfaria94.bolao.domain.Dinheiro
import io.github.marcosfaria94.bolao.domain.Efetivacao
import io.github.marcosfaria94.bolao.domain.Efetivacao.Situacao
import io.github.marcosfaria94.bolao.bolao
import io.github.marcosfaria94.bolao.data.Operacoes
import io.github.marcosfaria94.bolao.ui.comum.Icones
import io.github.marcosfaria94.bolao.ui.painel.RodapeDaSelecao
import io.github.marcosfaria94.bolao.ui.painel.contadorDeApostas
import io.github.marcosfaria94.bolao.ui.comum.TarjaDoConcurso
import io.github.marcosfaria94.bolao.ui.comum.confirmarApostas
import androidx.compose.ui.platform.LocalContext
import io.github.marcosfaria94.bolao.ui.tema.AzulMarinho
import io.github.marcosfaria94.bolao.ui.tema.Dourado
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * O botão da Loteria ([BotaoDeEfetivar]) e o título da janela dele ([JanelaDeEfetivar]). Na 0.45, um item do menu do app; da 0.42
 * à 0.44, um botão dentro da página do site; até a 0.41, o "Transcrever em lote" da barra de cima.
 */
const val EFETIVAR_APOSTAS = "Efetivar apostas"

/** O botão da janela (só o verbo, com o contador ao lado). */
const val EFETIVAR = "Efetivar"

/** A chave que marca e desmarca todos os jogos (desde a 0.46 "Todos", pedido do usuário: "predefinido como Todos"). */
const val MARCAR_TODOS = "Todos"

const val PERGUNTA_DO_EFETIVAR = "Quais jogos efetivar?"
const val FECHAR_EFETIVAR = "Fechar a janela de efetivar"
const val VERIFICAR_SESSAO = "Verificar a sessão de novo"
const val ENTRAR_NO_SITE = "Entrar no site"

/** O nome da caixa de marcar de cada aposta: "Marcar Aposta Nº3 (Mega-Sena 2950)". */
fun nomeDaMarca(l: Efetivacao.Linha): String = "Marcar ${l.item.titulo} (${l.modalidade.nome} ${l.concurso})"

/** O nome do cartão de cada modalidade, para quem não vê a tela (e os testes): "Marcar Quina, concurso 7196". */
fun nomeDoCartao(g: Efetivacao.Grupo): String = "Marcar ${g.modalidade.nome}, concurso ${g.concurso}"

/** O nome da seta que abre as apostas do cartão: "Ver as apostas da Quina 7196". */
fun nomeDaSeta(g: Efetivacao.Grupo, aberto: Boolean): String =
    (if (aberto) "Esconder" else "Ver") + " as apostas da ${g.modalidade.nome} ${g.concurso}"

/** "Concurso 7196 · Dom 27/12" (no especial, "Concurso 3100 (especial) · Sex 01/01"). */
fun textoDoConcurso(g: Efetivacao.Grupo): String =
    listOfNotNull("Concurso ${g.concurso}" + if (g.especial) " (especial)" else "", Efetivacao.dia(g.sorteio)).joinToString(" · ")

/**
 * A janela do "Efetivar apostas" (desde a 0.46, pedido do usuário: "ele abre uma msg box selecionável pra poder selecionar quais
 * jogos deseja efetivar, predefinido como Todos e com cards das modalidades"; de 0.42 a 0.45, uma tela inteira com a lista):
 * - **em cima**, a sessão do site (verificada ao abrir; com a conta fechada, o "Entrar no site" fecha a janela para entrar) e a
 *   chave "Todos", que já vem ligada;
 * - **no meio**, um cartão para cada modalidade (e concurso), com a tarja dela, quantas apostas e o preço: tocar no cartão
 *   marca ou desmarca todas as apostas dele; a seta mostra as apostas, para escolher uma por uma. Durante o lote e no fim, os
 *   cartões com apostas marcadas ficam abertos, com a situação de cada uma (na fila, indo, no carrinho, não foi). As que já
 *   estão no carrinho vêm desmarcadas e podem ser marcadas de novo (para quando saíram do carrinho do site);
 * - **embaixo**, quantas estão marcadas e o preço, o "Cancelar" e o "Efetivar" (antes de tudo o app confere a sessão de novo).
 * Com o parâmetro "Efetivação rápida", a janela já começa com todas. Durante o lote ela não fecha (o site está sendo usado).
 */
@Composable
fun JanelaDeEfetivar(estado: Estado, navegador: NavegadorDaCaixa, aoFechar: () -> Unit) {
    val ctx = LocalContext.current
    val escopo = rememberCoroutineScope()
    // O fim do último lote (desde a 0.44): quantas foram (e já ficaram confirmadas) e quantas não foram.
    var fim by remember { mutableStateOf<FimDoLote?>(null) }
    val lista = remember(estado) { Efetivacao.lista(estado, LocalDate.now()) }
    var escolhidas by remember { mutableStateOf(Efetivacao.preSelecionadas(lista, navegador.transcritas, navegador.situacoes)) }
    // Os cartões que a pessoa abriu ou fechou pela seta (sem isso: abertos no lote, fechados antes dele).
    val abertos = remember { mutableStateMapOf<String, Boolean>() }
    var rodou by remember { mutableStateOf(false) }
    val rodando = navegador.efetivando
    LaunchedEffect(Unit) { navegador.verificarSessao() }
    // No fim do lote: as que foram para o carrinho saem da marcação (as que não foram continuam marcadas).
    LaunchedEffect(rodando) {
        if (!rodando && rodou) escolhidas = escolhidas.filter { navegador.situacoes[it] != Situacao.NoCarrinho }.toSet()
    }
    fun situacao(l: Efetivacao.Linha) = Efetivacao.situacao(l, navegador.transcritas, navegador.situacoes)
    val marcadas = lista.filter { it.chave in escolhidas }
    fun marcar(linhas: List<Efetivacao.Linha>, sim: Boolean) {
        val chaves = linhas.map { it.chave }.toSet()
        escolhidas = if (sim) escolhidas + chaves else escolhidas - chaves
    }
    fun comecar(linhas: List<Efetivacao.Linha>) {
        if (linhas.isEmpty() || navegador.efetivando) return
        rodou = true
        fim = null
        abertos.clear()
        escopo.launch {
            navegador.efetivar(linhas)
            fim = depoisDoLote(ctx, linhas, navegador)
        }
    }
    // A "Efetivação rápida" (desde a 0.45, pedido do usuário: "bota todos jogos do carrinho de uma vez ao apertar o botão, sem
    // precisar selecionar e confirmar"): a janela abre já mandando todas as que não estão no carrinho.
    LaunchedEffect(Unit) {
        if (navegador.efetivarJa) {
            navegador.efetivarJa = false
            comecar(lista.filter { situacao(it) != Situacao.NoCarrinho })
        }
    }

    Dialog(
        onDismissRequest = { if (!rodando) aoFechar() },
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = !rodando),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 20.dp).widthIn(max = 520.dp).fillMaxWidth(),
        ) {
            Column {
                Row(Modifier.fillMaxWidth().padding(start = 22.dp, end = 8.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(EFETIVAR_APOSTAS, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    IconButton(onClick = aoFechar, enabled = !rodando) { Icon(Icons.Outlined.Close, FECHAR_EFETIVAR) }
                }
                FaixaDaSessao(
                    navegador.sessao,
                    rodando,
                    aoVerificar = { escopo.launch { navegador.verificarSessao() } },
                    aoEntrar = aoFechar,
                )
                if (rodou && !rodando) fim?.let { ResumoDoLote(it) }
                if (lista.isEmpty()) {
                    Text(
                        "Nenhuma aposta esperando o site.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 28.dp),
                    )
                } else {
                    ChaveDeTodos(
                        todos = lista.all { it.chave in escolhidas },
                        habilitada = !rodando,
                        aoMudar = { marcar(lista, it) },
                    )
                    LazyColumn(
                        Modifier.weight(1f, fill = false).fillMaxWidth(),
                        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 2.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(Efetivacao.grupos(lista), key = { "${it.modalidade}:${it.concurso}:${it.especial}" }) { g ->
                            val chave = "${g.modalidade}:${g.concurso}:${g.especial}"
                            val doLote = rodou && g.linhas.any { navegador.situacoes[it.chave] != null }
                            val aberto = abertos[chave] ?: doLote
                            CartaoDeEfetivar(
                                g,
                                escolhidas = escolhidas,
                                aberto = aberto,
                                habilitado = !rodando,
                                situacao = ::situacao,
                                aoMarcar = ::marcar,
                                aoAbrir = { abertos[chave] = !aberto },
                            )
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
                    TextButton(onClick = aoFechar, enabled = !rodando) { Text(if (rodou) "Fechar" else "Cancelar") }
                    Spacer(Modifier.width(4.dp))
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
                            Text(EFETIVAR, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

/** A pergunta e a chave "Todos" (ligada, todos os jogos vão; desligar desmarca todos). */
@Composable
private fun ChaveDeTodos(todos: Boolean, habilitada: Boolean, aoMudar: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(value = todos, enabled = habilitada, role = Role.Switch, onValueChange = aoMudar)
            .padding(start = 22.dp, end = 22.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(PERGUNTA_DO_EFETIVAR, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(10.dp))
        Text(MARCAR_TODOS, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(8.dp))
        Switch(checked = todos, onCheckedChange = null, enabled = habilitada)
    }
}

/**
 * O cartão de uma modalidade (e concurso): a tarja dela, a caixa de marcar (com uma parte das apostas marcada, um traço), quantas
 * apostas e o preço, o concurso e a seta que mostra as apostas. Marcado, com o contorno dourado; desmarcado, apagado.
 */
@Composable
private fun CartaoDeEfetivar(
    g: Efetivacao.Grupo,
    escolhidas: Set<String>,
    aberto: Boolean,
    habilitado: Boolean,
    situacao: (Efetivacao.Linha) -> Situacao,
    aoMarcar: (List<Efetivacao.Linha>, Boolean) -> Unit,
    aoAbrir: () -> Unit,
) {
    val marcadas = g.linhas.filter { it.chave in escolhidas }
    val estado = when (marcadas.size) {
        0 -> ToggleableState.Off
        g.linhas.size -> ToggleableState.On
        else -> ToggleableState.Indeterminate
    }
    val algum = marcadas.isNotEmpty()
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = if (algum) BorderStroke(2.5.dp, Dourado) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Column(
                Modifier
                    .triStateToggleable(estado, enabled = habilitado, role = Role.Checkbox) { aoMarcar(g.linhas, estado != ToggleableState.On) }
                    .semantics { contentDescription = nomeDoCartao(g) },
            ) {
                TarjaDoConcurso(g.modalidade, g.concurso, Modifier.fillMaxWidth().alpha(if (algum) 1f else 0.45f), altura = 42.dp, cantos = 0.dp)
                Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 2.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    TriStateCheckbox(state = estado, onClick = null, enabled = habilitado)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            contadorDeApostas(g.linhas.size) + " · " + Dinheiro.rs(g.linhas.sumOf { it.valor }),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(textoDoConcurso(g), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = aoAbrir) {
                        Icon(if (aberto) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, nomeDaSeta(g, aberto))
                    }
                }
            }
            if (aberto) {
                Column(Modifier.padding(start = 8.dp, end = 8.dp, bottom = 4.dp)) {
                    g.linhas.forEach { l ->
                        LinhaDeEfetivar(
                            l,
                            situacao(l),
                            marcada = l.chave in escolhidas,
                            habilitada = habilitado,
                            aoMarcar = { aoMarcar(listOf(l), l.chave !in escolhidas) },
                        )
                    }
                }
            }
        }
    }
}

/** A faixa da sessão do site, no alto da janela: verde (aberta), vermelha (expirada), cinza (verificando ou sem saber). */
@Composable
private fun FaixaDaSessao(s: Efetivacao.Sessao, rodando: Boolean, aoVerificar: () -> Unit, aoEntrar: () -> Unit) {
    val (fundo, frente) = when (s) {
        Efetivacao.Sessao.LOGADA -> if (isSystemInDarkTheme()) Color(0xFF2E7D32).copy(alpha = 0.28f) to Color(0xFF7CC98A) else Color(0xFF1B5E20).copy(alpha = 0.14f) to Color(0xFF2E7D32)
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

/** O lembrete do rodapé da janela (desde a 0.44; até a 0.43, "Depois de pagar, confirme aqui na faixa do carrinho"). */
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
        modifier = Modifier.padding(horizontal = 22.dp, vertical = 4.dp),
    )
}

/** Uma aposta do cartão aberto: a caixa de marcar, o título, o jogo e o preço, e a situação à direita (o porquê embaixo, se não foi). */
@Composable
private fun LinhaDeEfetivar(l: Efetivacao.Linha, s: Situacao, marcada: Boolean, habilitada: Boolean, aoMarcar: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (marcada) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceContainer,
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
    // Desde a 0.46 com o tom mais claro no tema escuro (o laranja e o verde quase sumiam no fundo).
    val escuro = isSystemInDarkTheme()
    val verde = if (escuro) Color(0xFF7CC98A) else Color(0xFF2E7D32)
    val (cor, icone) = when (s) {
        Situacao.NaoEfetivada -> (if (escuro) Color(0xFFF2B04C) else Color(0xFFB26A00)) to Icons.Outlined.Schedule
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
