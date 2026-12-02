package io.github.marcosfaria94.bolao.ui.painel

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.marcosfaria94.bolao.bolao
import io.github.marcosfaria94.bolao.data.Aposta
import io.github.marcosfaria94.bolao.data.Estado
import io.github.marcosfaria94.bolao.data.Operacoes
import io.github.marcosfaria94.bolao.domain.Dinheiro
import io.github.marcosfaria94.bolao.domain.Efetivacao
import io.github.marcosfaria94.bolao.domain.Especiais
import io.github.marcosfaria94.bolao.domain.Limites
import io.github.marcosfaria94.bolao.domain.Modalidade
import io.github.marcosfaria94.bolao.ui.aposta.volanteCompleto
import io.github.marcosfaria94.bolao.ui.comum.DialogoConfirmar
import io.github.marcosfaria94.bolao.ui.comum.DialogoSimNao
import io.github.marcosfaria94.bolao.ui.comum.LocalAvisos
import io.github.marcosfaria94.bolao.ui.comum.SeloModalidade
import io.github.marcosfaria94.bolao.ui.tema.AzulMarinho
import io.github.marcosfaria94.bolao.ui.tema.Dourado
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate

/** O endereço da tela dos rascunhos (desde a 0.44; a linha "Rascunhos" do Painel de Jogos). */
const val ROTA_RASCUNHOS = "rascunhos"

/** O endereço com a modalidade do filtro (desde a 0.45, o atalho da página do jogo): "rascunhos?modalidade=QUINA". */
const val PADRAO_RASCUNHOS = "rascunhos?modalidade={modalidade}"

/** O endereço da tela dos rascunhos com o filtro na modalidade [m] (null = todas). */
fun rotaDosRascunhos(m: Modalidade?): String = if (m == null) ROTA_RASCUNHOS else "$ROTA_RASCUNHOS?modalidade=${m.name}"

/** O título da tela (desde a 0.44, pedido do usuário: "transforme o título Apostas não registradas por Rascunhos"). */
const val TITULO_RASCUNHOS = "Rascunhos"

/** A chave que marca e desmarca todos (desde a 0.45, pedido do usuário: "o botão Todos/Nenhum vira um ON/OFF"). */
const val MARCAR_TODOS_OS_RASCUNHOS = "Todos"

/** O filtro de todas as modalidades (desde a 0.45). */
const val TODAS_AS_MODALIDADES = "Todas"
const val ABRIR_O_RASCUNHO = "Abrir o rascunho"

/** Os botões do rodapé (desde a 0.45, pedido do usuário: "colocar na descrição do botão apenas Registrar; adicionar um segundo botão Excluir"). */
const val REGISTRAR_RASCUNHOS = "Registrar"
const val EXCLUIR_RASCUNHOS = "Excluir"

/** O botão do lote até a 0.44: "Registrar 3 apostas em lote", "Registrar 1 aposta" (o número continua no título da janela). */
fun textoDoLoteDeRascunhos(apostas: Int): String = if (apostas == 1) "Registrar 1 aposta" else "Registrar $apostas apostas em lote"

/** O contador do rodapé (desde a 0.45, ao lado dos botões; até a 0.44, "2 de 3 marcados · R$ 9,00" no alto): "3 jogos". */
fun contadorDeJogos(jogos: Int): String = if (jogos == 1) "1 jogo" else "$jogos jogos"

/** O contador das apostas da área de efetivar (desde a 0.45): "3 apostas". */
fun contadorDeApostas(apostas: Int): String = if (apostas == 1) "1 aposta" else "$apostas apostas"

/** O nome da caixa de marcar de cada rascunho: "Marcar o rascunho da Quina 7173 (05 12 33 47 71)". */
fun nomeDaMarcaDoRascunho(a: Aposta): String =
    "Marcar o rascunho da ${a.modalidade.nome} ${a.concurso} (${io.github.marcosfaria94.bolao.domain.Transcricao.detalhe(a)})"

/** Por que o rascunho [a] não pode ser registrado agora ([sorteado]: o concurso dele já foi sorteado e o resultado não chegou); null = pode. */
fun impedimentoDoRascunho(a: Aposta, sorteado: Boolean): String? = when {
    !volanteCompleto(a) -> "Falta completar o volante."
    a.concurso <= 0 -> "Falta o número do concurso: abra o rascunho para o app consultar a Caixa."
    a.valor <= 0 -> "Falta o preço da aposta simples (Ajustes > Parâmetros)."
    sorteado -> "O concurso ${a.concurso} já foi sorteado e o resultado ainda não chegou."
    else -> null
}

/** O texto da janela do lote: quanto sai do saldo e o que fazer depois. */
fun textoDaJanelaDoLote(apostas: Int, total: Long, individual: Boolean): String =
    "Desconta ${Dinheiro.rs(total)} do saldo." + if (individual) {
        ""
    } else if (apostas == 1) {
        " Depois, efetive a aposta na aba Loteria (menu \"<\", \"Efetivar apostas\")."
    } else {
        " Depois, efetive as apostas na aba Loteria (menu \"<\", \"Efetivar apostas\")."
    }

/** O aviso depois do lote: "Apostas Nº3 a Nº6 registradas: efetive na aba Loteria." */
fun mensagemDoLoteDeRascunhos(feitas: List<Aposta>, individual: Boolean): String {
    if (feitas.isEmpty()) return "Nenhuma aposta registrada."
    val numeros = feitas.map { it.numero }
    val texto = if (feitas.size == 1) "Aposta Nº${numeros[0]} registrada" else "Apostas Nº${numeros.min()} a Nº${numeros.max()} registradas"
    return texto + if (individual) "." else ": efetive na aba Loteria."
}

/** A janela do "Excluir" dos rascunhos (desde a 0.45). */
fun tituloDaExclusaoDeRascunhos(n: Int): String = if (n == 1) "Excluir o rascunho?" else "Excluir os $n rascunhos?"
fun textoDaExclusaoDeRascunhos(n: Int): String =
    if (n == 1) "O rascunho sai do app. Nada é descontado do saldo." else "Os rascunhos saem do app. Nada é descontado do saldo."
fun avisoDaExclusaoDeRascunhos(n: Int): String = if (n == 1) "Rascunho excluído." else "$n rascunhos excluídos."

/** Os rascunhos que o filtro [filtro] mostra (null = todas as modalidades). */
fun rascunhosDoFiltro(rascunhos: List<Aposta>, filtro: Modalidade?): List<Aposta> =
    if (filtro == null) rascunhos else rascunhos.filter { it.modalidade == filtro }

/**
 * Os rascunhos (desde a 0.44, pedido do usuário: "transforme o título Apostas não registradas por Rascunhos... permita
 * que a mesma modalidade possa fazer vários rascunhos... crie botão para Registrar apostas em lote na parte dos
 * Rascunhos"). A lista separa por modalidade e concurso; cada rascunho tem a caixa de marcar (os prontos vêm marcados), o
 * jogo em bolas, o preço e a seta que abre o rascunho no volante.
 *
 * Desde a 0.45 (pedido do usuário): no alto, a chave "Todos" (ligada, marca todos os que aparecem; desligada, desmarca) e o
 * filtro das modalidades ("Todas" ou uma delas; [modalidadeInicial]: a do atalho da página do jogo); embaixo, quantos
 * jogos estão marcados e o preço deles, ao lado do "Excluir" (com a janela de confirmação) e do "Registrar" (registra os
 * marcados prontos de uma vez, como o "Registrar aposta" do volante: com a janela, a não ser com o parâmetro "Registrar
 * sem confirmação", respeitando o stop loss e o "Não jogar sem saldo"). Sem rascunho, um aviso.
 */
@Composable
fun RascunhosTela(estado: Estado, abrir: (String) -> Unit, modalidadeInicial: Modalidade? = null) {
    val ctx = LocalContext.current
    val repo = remember { ctx.bolao.repo }
    val indices = remember { ctx.bolao.indices }
    val itens by indices.itens.collectAsStateWithLifecycle()
    val consultas by indices.consultas.collectAsStateWithLifecycle()
    val avisos = LocalAvisos.current
    val escopo = rememberCoroutineScope()
    val hoje = LocalDate.now()
    val rascunhos = Operacoes.rascunhos(estado)
    fun sorteado(m: Modalidade, concurso: Int): Boolean =
        concurso == itens[m]?.proximoNumero && indices.situacao(m, Instant.now(), itens, consultas).sorteado
    val impedimentos = rascunhos.associate { it.id to impedimentoDoRascunho(it, sorteado(it.modalidade, it.concurso)) }
    var filtro by remember { mutableStateOf(modalidadeInicial) }
    val modalidades = rascunhos.map { it.modalidade }.distinct().sortedBy { it.ordinal }
    val visiveis = rascunhosDoFiltro(rascunhos, filtro)
    // Os prontos vêm marcados (um rascunho novo que chega com a tela aberta, também); o que se desmarca fica guardado.
    var desmarcados by remember { mutableStateOf(emptySet<String>()) }
    var marcadosAMais by remember { mutableStateOf(emptySet<String>()) }
    fun marcado(a: Aposta) = a.id in marcadosAMais || (impedimentos[a.id] == null && a.id !in desmarcados)
    val marcados = visiveis.filter { marcado(it) }
    val paraRegistrar = marcados.filter { impedimentos[it.id] == null }
    fun registraveis(lista: List<Aposta>) = lista.map { Operacoes.comoVaiSerRegistrado(estado, it) }
    val apostas = registraveis(paraRegistrar).sumOf { Operacoes.apostasDoRegistro(it) }
    val total = registraveis(paraRegistrar).sumOf { it.valor * Operacoes.apostasDoRegistro(it) }
    val totalMarcado = registraveis(marcados).sumOf { it.valor * Operacoes.apostasDoRegistro(it) }
    var perguntar by remember { mutableStateOf(false) }
    var excluir by remember { mutableStateOf<List<Aposta>?>(null) }
    var registrando by remember { mutableStateOf(false) }

    fun marcar(a: Aposta, sim: Boolean) {
        if (sim) {
            desmarcados = desmarcados - a.id
            if (impedimentos[a.id] != null) marcadosAMais = marcadosAMais + a.id
        } else {
            desmarcados = desmarcados + a.id
            marcadosAMais = marcadosAMais - a.id
        }
    }
    fun marcarTodos(sim: Boolean) = visiveis.forEach { marcar(it, sim) }

    fun registrar(ids: List<String>) {
        registrando = true
        escopo.launch {
            try {
                var feitas: List<Aposta> = emptyList()
                repo.atualizar { e ->
                    val (x, lista) = Operacoes.registrarEmLote(e, ids, LocalDate.now(), System.currentTimeMillis())
                    feitas = lista
                    // O k1, o k2 e as odds do concurso ficam guardados na aposta (desde a 0.21).
                    Operacoes.guardarIndices(x, indices.itens.value, indices::resultadoDoEspecial)
                }
                avisos.showSnackbar(mensagemDoLoteDeRascunhos(feitas, estado.individual))
            } catch (t: Throwable) {
                avisos.showSnackbar("Não foi possível registrar: ${t.message}")
            } finally {
                registrando = false
            }
        }
    }
    fun pedirRegistro() {
        Limites.bloqueio(estado, apostas, total, hoje)?.let { escopo.launch { avisos.showSnackbar(it) }; return }
        if (estado.parametros.semConfirmacao) registrar(paraRegistrar.map { it.id }) else perguntar = true
    }

    Column(Modifier.fillMaxSize()) {
        if (rascunhos.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Outlined.EditNote, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(40.dp))
                    Text(SEM_RASCUNHOS, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            return@Column
        }
        MarcarEFiltrar(
            todos = visiveis.isNotEmpty() && visiveis.all { marcado(it) },
            rotuloDaChave = MARCAR_TODOS_OS_RASCUNHOS,
            habilitado = !registrando && visiveis.isNotEmpty(),
            aoMarcarTodos = ::marcarTodos,
            modalidades = modalidades,
            filtro = filtro,
            aoFiltrar = { filtro = it },
        )
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 12.dp)) {
            gruposDosRascunhos(visiveis).forEach { g ->
                item(key = "g:${g.modalidade}:${g.concurso}") { CabecalhoDosRascunhos(g) }
                g.rascunhos.forEach { a ->
                    item(key = a.id) {
                        LinhaDoRascunho(
                            estado, a,
                            impedimento = impedimentos[a.id],
                            marcado = marcado(a),
                            habilitado = !registrando,
                            aoMarcar = { marcar(a, !marcado(a)) },
                            aoAbrir = { abrir("aposta/${a.id}") },
                        )
                    }
                }
            }
        }
        HorizontalDivider()
        RodapeDaSelecao(
            quantos = contadorDeJogos(marcados.size),
            valor = Dinheiro.rs(totalMarcado),
        ) {
            OutlinedButton(
                onClick = { excluir = marcados },
                enabled = marcados.isNotEmpty() && !registrando,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                border = BorderStroke(1.dp, if (marcados.isNotEmpty() && !registrando) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant),
                contentPadding = PaddingValues(horizontal = 14.dp),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(EXCLUIR_RASCUNHOS, fontWeight = FontWeight.Bold, maxLines = 1)
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = { pedirRegistro() },
                enabled = paraRegistrar.isNotEmpty() && !registrando,
                colors = ButtonDefaults.buttonColors(containerColor = AzulMarinho, contentColor = Dourado),
                contentPadding = PaddingValues(horizontal = 16.dp),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                if (registrando) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Dourado)
                } else {
                    Icon(Icons.Outlined.EditNote, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(REGISTRAR_RASCUNHOS, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }

    if (perguntar) {
        DialogoSimNao(
            titulo = if (apostas == 1) "Deseja registrar a aposta?" else "Deseja registrar as $apostas apostas?",
            texto = textoDaJanelaDoLote(apostas, total, estado.individual),
            aoNao = { perguntar = false },
            aoSim = {
                perguntar = false
                registrar(paraRegistrar.map { it.id })
            },
        )
    }
    excluir?.let { lista ->
        DialogoConfirmar(
            titulo = tituloDaExclusaoDeRascunhos(lista.size),
            texto = textoDaExclusaoDeRascunhos(lista.size),
            confirmar = EXCLUIR_RASCUNHOS,
            aoConfirmar = {
                excluir = null
                escopo.launch {
                    try {
                        val anexos = lista.mapNotNull { it.comprovante }
                        repo.atualizar { e -> lista.fold(e) { x, a -> Operacoes.excluirRascunho(x, a.id) } }
                        anexos.forEach { repo.apagarSeSolto(it) }
                        avisos.showSnackbar(avisoDaExclusaoDeRascunhos(lista.size))
                    } catch (t: Throwable) {
                        avisos.showSnackbar("Não foi possível excluir: ${t.message}")
                    }
                }
            },
            aoFechar = { excluir = null },
        )
    }
}

/**
 * O alto das telas de escolher em lote (desde a 0.45, pedido do usuário: "o botão Todos/Nenhum vira um ON/OFF e surge a
 * opção de filtrar por modalidade"; nos Rascunhos e no "Efetivar apostas"): a chave [rotuloDaChave] ([todos]: todos os
 * que aparecem estão marcados) e, com mais de uma modalidade (ou com o filtro numa), os filtros: [TODAS_AS_MODALIDADES] e
 * cada modalidade de [modalidades].
 */
@Composable
fun MarcarEFiltrar(
    todos: Boolean,
    rotuloDaChave: String,
    habilitado: Boolean,
    aoMarcarTodos: (Boolean) -> Unit,
    modalidades: List<Modalidade>,
    filtro: Modalidade?,
    aoFiltrar: (Modalidade?) -> Unit,
) {
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier
                .toggleable(value = todos, enabled = habilitado, role = Role.Switch, onValueChange = aoMarcarTodos)
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Switch(checked = todos, onCheckedChange = null, enabled = habilitado)
            Spacer(Modifier.width(8.dp))
            Text(rotuloDaChave, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.width(12.dp))
        if (modalidades.size > 1 || filtro != null) {
            Row(
                Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(selected = filtro == null, onClick = { aoFiltrar(null) }, label = { Text(TODAS_AS_MODALIDADES) })
                (modalidades + listOfNotNull(filtro)).distinct().sortedBy { it.ordinal }.forEach { m ->
                    FilterChip(selected = filtro == m, onClick = { aoFiltrar(m) }, label = { Text(m.nome, maxLines = 1) })
                }
                Spacer(Modifier.width(8.dp))
            }
        }
    }
}

/**
 * O rodapé das telas de escolher em lote (desde a 0.45, pedido do usuário: "próximo desses botões aparece quantos jogos
 * foram selecionados e o preço respectivo da seleção"): à esquerda, [quantos] e [valor]; à direita, os [botoes].
 */
@Composable
fun RodapeDaSelecao(quantos: String, valor: String, emCima: (@Composable () -> Unit)? = null, botoes: @Composable RowScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 10.dp)) {
        emCima?.invoke()
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
                Text(quantos, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(valor, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
            botoes()
        }
    }
}

/**
 * O atalho dos rascunhos (desde a 0.45, pedido do usuário): no Painel de Jogos, logo abaixo dos jogos favoritos (os
 * rascunhos saíram das pendências), e na página do jogo, acima do volante, com os rascunhos da modalidade. O ícone, o
 * [titulo], quantos são e a seta; o toque abre a tela dos rascunhos.
 */
@Composable
fun AtalhoDosRascunhos(titulo: String, quantos: Int, modifier: Modifier = Modifier, aoTocar: () -> Unit) {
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
            Box(Modifier.size(32.dp).background(COR_DOS_RASCUNHOS.copy(alpha = 0.18f), CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.EditNote, contentDescription = null, tint = COR_DOS_RASCUNHOS, modifier = Modifier.size(20.dp))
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

/** A cor dos rascunhos (a da linha "Rascunhos" das pendências até a 0.44). */
val COR_DOS_RASCUNHOS = Color(0xFFE07B1F)

/** O título do atalho da página do jogo: "Rascunhos da Quina". */
fun tituloDoAtalhoDosRascunhos(m: Modalidade): String = "Rascunhos da ${m.nome}"

/** A tela dos rascunhos sem nenhum. */
const val SEM_RASCUNHOS = "Nenhum rascunho. Os volantes completos que você não registra ficam aqui."

/** Um grupo da lista dos rascunhos: a modalidade, o concurso, o dia do sorteio e os rascunhos dele. */
data class GrupoDeRascunhos(val modalidade: Modalidade, val concurso: Int, val sorteio: LocalDate?, val rascunhos: List<Aposta>)

/** Os rascunhos por modalidade (na ordem do app) e, dentro dela, por concurso (o sorteio mais próximo primeiro); os mais novos primeiro. */
fun gruposDosRascunhos(rascunhos: List<Aposta>): List<GrupoDeRascunhos> =
    rascunhos.groupBy { it.modalidade }.toList().sortedBy { it.first.ordinal }.flatMap { (m, lista) ->
        lista.groupBy { it.concurso }.toList()
            .sortedWith(compareBy({ it.second.firstNotNullOfOrNull { a -> a.dataSorteio } ?: LocalDate.MAX }, { it.first }))
            .map { (c, ls) -> GrupoDeRascunhos(m, c, ls.firstNotNullOfOrNull { it.dataSorteio }, ls.sortedByDescending { it.criadaEm }) }
    }

@Composable
private fun CabecalhoDosRascunhos(g: GrupoDeRascunhos) {
    Row(Modifier.fillMaxWidth().padding(start = 4.dp, top = 14.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        SeloModalidade(g.modalidade, tamanho = 24.dp)
        Spacer(Modifier.width(8.dp))
        Text(g.modalidade.nome, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        val especial = Especiais.doConcurso(g.modalidade, g.concurso)
        Text(
            listOfNotNull(
                if (g.concurso > 0) " · Concurso ${g.concurso}" else " · Sem concurso",
                especial?.let { " (${it.nome})" },
                Efetivacao.dia(g.sorteio)?.let { " · $it" },
            ).joinToString(""),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Um rascunho: a caixa de marcar, o jogo em bolas, o preço (e quantas apostas, com a teimosinha ou a espelho) e a seta. */
@Composable
private fun LinhaDoRascunho(
    estado: Estado,
    a: Aposta,
    impedimento: String?,
    marcado: Boolean,
    habilitado: Boolean,
    aoMarcar: () -> Unit,
    aoAbrir: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (marcado) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
    ) {
        Row(
            Modifier
                .clickable(enabled = habilitado, role = Role.Checkbox, onClick = aoMarcar)
                .padding(start = 4.dp, end = 2.dp, top = 6.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = marcado,
                onCheckedChange = { aoMarcar() },
                enabled = habilitado,
                modifier = Modifier.semantics { contentDescription = nomeDaMarcaDoRascunho(a) },
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                DezenasDoJogo(a.modalidade, a.numeros, a.trevos, a.extra, a.palpitesLoteca, a.bilheteFederal, vazio = true)
                val final = Operacoes.comoVaiSerRegistrado(estado, a)
                val n = Operacoes.apostasDoRegistro(final)
                Text(
                    Dinheiro.rs(final.valor * n) + if (n > 1) " · $n apostas" else "",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (impedimento != null) {
                    Text(impedimento, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
            IconButton(onClick = aoAbrir) {
                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = ABRIR_O_RASCUNHO)
            }
        }
    }
}
