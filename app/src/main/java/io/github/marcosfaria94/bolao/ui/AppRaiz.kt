package io.github.marcosfaria94.bolao.ui

import io.github.marcosfaria94.bolao.ui.comum.LIMIAR_DA_PAGINA
import io.github.marcosfaria94.bolao.ui.caixa.FaseDoDeslize
import io.github.marcosfaria94.bolao.ui.jogos.modalidadeDoPedido
import io.github.marcosfaria94.bolao.ui.jogos.PREFIXO_DA_CALCULADORA
import io.github.marcosfaria94.bolao.ui.jogos.EscolhaDasEstatisticas
import io.github.marcosfaria94.bolao.ui.jogos.rotaDasEstatisticas
import io.github.marcosfaria94.bolao.ui.jogos.CalculadoraPopup
import android.Manifest
import android.content.Context
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import io.github.marcosfaria94.bolao.notificacoes.Despertador
import io.github.marcosfaria94.bolao.notificacoes.SegundoPlano
import io.github.marcosfaria94.bolao.ui.comum.BarraDaTela
import androidx.compose.runtime.mutableStateListOf
import io.github.marcosfaria94.bolao.ui.comum.FiltroHome
import io.github.marcosfaria94.bolao.ui.comum.LocalBarraDaTela
import io.github.marcosfaria94.bolao.ui.home.FiltroTela
import io.github.marcosfaria94.bolao.ui.comum.IndicadorDoPuxao
import io.github.marcosfaria94.bolao.ui.comum.acompanharPuxao
import io.github.marcosfaria94.bolao.ui.comum.deslizarParaFechar
import io.github.marcosfaria94.bolao.ui.comum.rememberPuxaoAlemDaBorda
import io.github.marcosfaria94.bolao.ui.tema.AmareloSino
import io.github.marcosfaria94.bolao.ui.comum.PuxarParaVoltar
import io.github.marcosfaria94.bolao.ui.comum.soltarDasPaginas
import io.github.marcosfaria94.bolao.ui.painel.PainelDeJogosTela
import io.github.marcosfaria94.bolao.ui.painel.ROTA_PAINEL
import io.github.marcosfaria94.bolao.ui.tema.coresDoPainel
import androidx.compose.foundation.isSystemInDarkTheme
import io.github.marcosfaria94.bolao.ui.jogos.IndicesTela
import io.github.marcosfaria94.bolao.ui.jogos.ROTA_INDICES
import io.github.marcosfaria94.bolao.ui.jogos.ROTA_ESTATISTICAS
import io.github.marcosfaria94.bolao.ui.jogos.TITULO_ESTATISTICAS
import io.github.marcosfaria94.bolao.ui.jogos.EstatisticasTela
import io.github.marcosfaria94.bolao.ui.painel.IconeDoPainel
import io.github.marcosfaria94.bolao.ui.painel.quantasPendencias
import io.github.marcosfaria94.bolao.ui.painel.resumoDasPendencias
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.ui.input.nestedscroll.nestedScroll
import java.time.LocalDate
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import io.github.marcosfaria94.bolao.bolao
import io.github.marcosfaria94.bolao.data.Aposta
import io.github.marcosfaria94.bolao.data.Estado
import io.github.marcosfaria94.bolao.data.Indices
import io.github.marcosfaria94.bolao.data.Operacoes
import io.github.marcosfaria94.bolao.data.Pendencias
import io.github.marcosfaria94.bolao.domain.Modalidade
import io.github.marcosfaria94.bolao.notificacoes.Notificador
import io.github.marcosfaria94.bolao.notificacoes.Vigia
import io.github.marcosfaria94.bolao.ui.ajustes.AjustesTela
import io.github.marcosfaria94.bolao.ui.ajustes.AjustesSecaoTela
import io.github.marcosfaria94.bolao.ui.ajustes.ROTA_SECAO_AJUSTES
import io.github.marcosfaria94.bolao.ui.ajustes.SecaoAjuste
import io.github.marcosfaria94.bolao.notificacoes.Toque
import androidx.compose.material3.AlertDialog
import io.github.marcosfaria94.bolao.ui.aporte.AporteTela
import io.github.marcosfaria94.bolao.ui.atualizacao.AtualizacaoViewModel
import io.github.marcosfaria94.bolao.ui.atualizacao.DialogosAtualizacao
import io.github.marcosfaria94.bolao.ui.cadastro.CadastroTela
import io.github.marcosfaria94.bolao.ui.caixa.CaixaTela
import io.github.marcosfaria94.bolao.ui.caixa.NavegadorDaCaixa
import io.github.marcosfaria94.bolao.ui.caixa.PaginaFixaDaCaixa
import io.github.marcosfaria94.bolao.ui.caixa.ROTA_CAIXA
import io.github.marcosfaria94.bolao.ui.caixa.ROTULO_CAIXA
import io.github.marcosfaria94.bolao.ui.caixa.ROTA_EFETIVAR
import io.github.marcosfaria94.bolao.ui.painel.PADRAO_RASCUNHOS
import io.github.marcosfaria94.bolao.ui.painel.RascunhosTela
import io.github.marcosfaria94.bolao.ui.painel.TITULO_RASCUNHOS
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import io.github.marcosfaria94.bolao.ui.caixa.TITULO_CAIXA
import io.github.marcosfaria94.bolao.ui.caixa.tecladoAberto
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import io.github.marcosfaria94.bolao.ui.comprovantes.ComprovantesTela
import io.github.marcosfaria94.bolao.ui.comum.BarraTitulo
import io.github.marcosfaria94.bolao.ui.comum.ComprovanteTela
import io.github.marcosfaria94.bolao.ui.comum.Icones
import io.github.marcosfaria94.bolao.ui.comum.LocalAvisos
import io.github.marcosfaria94.bolao.ui.painel.FavoritosTela
import io.github.marcosfaria94.bolao.ui.painel.TITULO_FAVORITOS
import io.github.marcosfaria94.bolao.ui.painel.JogosAnterioresTela
import io.github.marcosfaria94.bolao.ui.painel.FiltroDosAnteriores
import io.github.marcosfaria94.bolao.ui.painel.FiltroDosAnterioresTela
import io.github.marcosfaria94.bolao.ui.painel.JogosEmAndamentoTela
import io.github.marcosfaria94.bolao.ui.painel.ROTA_ANTERIORES
import io.github.marcosfaria94.bolao.ui.painel.ROTA_EM_ANDAMENTO
import io.github.marcosfaria94.bolao.ui.painel.ROTA_FILTRO_ANTERIORES
import io.github.marcosfaria94.bolao.ui.painel.TITULO_EM_ANDAMENTO
import io.github.marcosfaria94.bolao.ui.painel.ROTA_FAVORITOS
import io.github.marcosfaria94.bolao.ui.painel.TITULO_ANTERIORES
import io.github.marcosfaria94.bolao.ui.extincao.ExtincaoTela
import io.github.marcosfaria94.bolao.ui.extrato.ExtratoTela
import io.github.marcosfaria94.bolao.ui.home.HomeTela
import io.github.marcosfaria94.bolao.ui.financeiro.SaldoTela
import io.github.marcosfaria94.bolao.ui.ajustes.IntegridadeTela
import io.github.marcosfaria94.bolao.ui.jogos.JogosTela
import io.github.marcosfaria94.bolao.ui.jogos.ModalidadeTela
import io.github.marcosfaria94.bolao.ui.rateio.RateioTela
import io.github.marcosfaria94.bolao.ui.sessoes.BotaoDaSessao
import io.github.marcosfaria94.bolao.ui.sessoes.ROTA_SESSOES
import io.github.marcosfaria94.bolao.ui.sessoes.SessoesTela
import io.github.marcosfaria94.bolao.ui.sessoes.TITULO_SESSOES
import io.github.marcosfaria94.bolao.ui.teste.DialogoSairDoTeste
import io.github.marcosfaria94.bolao.ui.teste.FaixaModoTeste
import io.github.marcosfaria94.bolao.ui.tema.Barra
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.YearMonth

/**
 * As abas da barra de baixo, nesta ordem: as mesmas nos dois modos. Desde a 0.32 a Caixa é a terceira (pedido do
 * usuário; na 0.31 era um botão depois dos Ajustes). Na 0.36 e na 0.37 a Caixa não girava com as outras (abria só
 * tocando no botão); desde a 0.38 (pedido do usuário) ela volta para a roda: dos Jogos, deslizando, a Caixa; na página
 * do site, com o cadeado aberto, deslizar para os lados passa para a próxima tela ([NavegadorDaCaixa.destravada]).
 * [titulo]: o da barra de cima (a Caixa diz "Loterias Caixa").
 */
private enum class Aba(val rota: String, val rotulo: String, val icone: ImageVector, val iconeEscolhido: ImageVector, val titulo: String = rotulo) {
    HOME("home", "Home", Icons.Outlined.Home, Icons.Filled.Home),
    // Desde a 0.31, as cartas (até a 0.30, o trevo, que passou para o botão da Caixa).
    JOGOS("jogos", "Jogos", Icones.Cartas, Icones.CartasCheias),
    CAIXA(ROTA_CAIXA, ROTULO_CAIXA, Icones.TrevoDaCaixa, Icones.TrevoDaCaixaEscolhido, TITULO_CAIXA),
    AJUSTES("ajustes", "Ajustes", Icons.Outlined.Settings, Icons.Filled.Settings),
}

/**
 * As abas giram em círculo: da Home, deslizando para a direita, os Ajustes; dos Ajustes, para a
 * esquerda, a Home, com a mesma animação das outras trocas (até a 0.15 era um puxão além da borda e a
 * troca acontecia de uma vez). O pager tem muitas páginas e a aba de cada uma é o resto da divisão.
 */
private const val VOLTAS_DAS_ABAS = 1000

/**
 * As abas que se trocam deslizando o dedo: todas (de 0.32 a 0.35 também; na 0.36 e na 0.37 sem a Caixa, que abria por
 * cima das outras; desde a 0.38 de novo com ela).
 */
private val ABAS_QUE_GIRAM = listOf(Aba.HOME, Aba.JOGOS, Aba.CAIXA, Aba.AJUSTES)

private fun abaDa(pagina: Int): Aba = ABAS_QUE_GIRAM[pagina.mod(ABAS_QUE_GIRAM.size)]

/** A página da aba [aba] (uma das que giram) mais perto da página [atual] (sem dar a volta inteira). */
private fun paginaDa(aba: Aba, atual: Int): Int {
    val n = ABAS_QUE_GIRAM.size
    val d = (ABAS_QUE_GIRAM.indexOf(aba).coerceAtLeast(0) - atual.mod(n)).mod(n)
    return atual + if (d > n / 2) d - n else d
}

/**
 * A página onde as abas param ao soltar o deslize da página da Caixa (desde a 0.38): [comeco] = a página de quando o dedo
 * começou, [agora] = onde as abas estão (fracionado), [velocidade] = do dedo (px/s; negativa = para a esquerda, a
 * próxima tela). Passou de [LIMIAR_DA_PAGINA] ou foi rápido: a vizinha; senão, volta.
 */
internal fun paginaAoSoltar(comeco: Int, agora: Float, velocidade: Float): Int {
    val andou = agora - comeco
    return when {
        andou > LIMIAR_DA_PAGINA -> comeco + 1
        andou < -LIMIAR_DA_PAGINA -> comeco - 1
        velocidade < -VELOCIDADE_DA_TROCA -> comeco + 1
        velocidade > VELOCIDADE_DA_TROCA -> comeco - 1
        else -> comeco
    }
}

/** A velocidade do deslize rápido na página da Caixa (px/s), a mesma das telas que fecham deslizando. */
private const val VELOCIDADE_DA_TROCA = 900f

/** Telas que não limpam o filtro do Histórico: o próprio "Filtrar", os Comprovantes e o Painel de Jogos. */
private val MANTEM_O_FILTRO = setOf(ROTA_FILTRO, ROTA_COMPROVANTES, ROTA_PAINEL, ROTA_FAVORITOS, ROTA_ANTERIORES, ROTA_FILTRO_ANTERIORES, ROTA_EM_ANDAMENTO, PADRAO_RASCUNHOS)

/** Telas sem a seta de voltar na barra de cima (fecham deslizando o dedo, puxando para baixo ou pelo voltar do celular). */
private val SEM_SETA = setOf(
    "aporte", "rateio", "extrato", "extrato/{mes}", ROTA_FILTRO, "saldo", ROTA_COMPROVANTES, ROTA_PAINEL, ROTA_SECAO_AJUSTES, "integridade",
    ROTA_INDICES, ROTA_SESSOES, ROTA_FAVORITOS, ROTA_ANTERIORES, ROTA_FILTRO_ANTERIORES, ROTA_EM_ANDAMENTO, ROTA_ESTATISTICAS, PADRAO_RASCUNHOS,
)

/** A página do jogo (o volante, a aposta aberta ou os Detalhes): nos Detalhes, o título "← Aposta" também volta. */
private val ROTAS_DO_JOGO = setOf("modalidade/{nome}", "nova/{nome}", "detalhes/{nome}", "aposta/{id}", "apuracao/{id}", ROTA_ESPECIAL)

/** A página de um concurso especial (desde a 0.27): "especial/MEGA_SENA/3100" (com "?detalhes=true", já nos Detalhes). */
private const val ROTA_ESPECIAL = "especial/{nome}/{concurso}?detalhes={detalhes}"

/** A tela das abas (as páginas que se trocam deslizando o dedo para os lados). */
private const val ROTA_ABAS = "abas"
private const val ROTA_FILTRO = "filtro"

/** Comprovantes: até a 0.12 era uma aba; agora abre pelas pendências do resumo do Painel de Jogos. */
private const val ROTA_COMPROVANTES = Pendencias.ABA_COMPROVANTES

/**
 * O Painel de Jogos e os endereços antigos: os jogos em andamento e as Notificações (saíram na 0.17; as
 * pendências ficaram no resumo do Painel de Jogos e os avisos antigos do celular ainda abrem "notificacoes").
 */
private val PARA_O_PAINEL = setOf(ROTA_PAINEL, "em-andamento", "nao-sorteados", "notificacoes")

/** Itens dos Ajustes que até a 0.15 tinham tela própria (hoje ficam direto na lista). */
private val PARA_OS_AJUSTES = setOf("ajustes/atualizacao", "ajustes/creditos")

/** Endereços antigos (avisos de versões anteriores): "financeiro" e "apostas" eram abas; "apostar", a Nova aposta. */
private val PARA_A_HOME = setOf("painel", "financeiro", "apostas")

@Composable
fun AppRaiz() {
    val ctx = LocalContext.current
    val sessoes = ctx.bolao.sessoes
    // A sessão em uso (desde a 0.21): trocar de sessão recomeça tudo (os dados, a navegação), na mesma aba.
    val ativa by sessoes.ativa.collectAsStateWithLifecycle()
    val avisos = remember { SnackbarHostState() }
    val atualizacao: AtualizacaoViewModel = viewModel()
    // A versão nova é conferida sozinha ao abrir o app e, ao voltar para ele, a cada 6 horas no máximo (desde a 0.26
    // a linha "Atualização" saiu dos Ajustes): havendo, aparece a janela "Nova versão".
    LifecycleResumeEffect(atualizacao) {
        atualizacao.verificarAoVoltar()
        onPauseOrDispose {}
    }
    // A aba de agora: ao trocar de sessão (ou entrar e sair do modo de teste) a navegação recomeça, mas na mesma aba.
    var abaGuardada by rememberSaveable { mutableStateOf(Aba.HOME.name) }

    CompositionLocalProvider(LocalAvisos provides avisos) {
        key(ativa) {
            RaizDaSessao(ativa, atualizacao, Aba.entries.firstOrNull { it.name == abaGuardada } ?: Aba.HOME) { abaGuardada = it.name }
        }
        DialogosAtualizacao(atualizacao)
    }
}

/** O app numa sessão: o carregamento, a extinção em andamento, o cadastro ou as telas. */
@Composable
private fun RaizDaSessao(sessao: String, atualizacao: AtualizacaoViewModel, abaInicial: Aba, aoMudarDeAba: (Aba) -> Unit) {
    val ctx = LocalContext.current
    val repo = remember(sessao) { ctx.bolao.sessoes.repo(sessao) }
    val estado by repo.estado.collectAsStateWithLifecycle()
    val aviso by repo.aviso.collectAsStateWithLifecycle()
    val teste = repo.emTeste
    val recomeco by ctx.bolao.sessoes.recomecos.collectAsStateWithLifecycle()
    val avisos = LocalAvisos.current

    LaunchedEffect(aviso) {
        aviso?.let {
            avisos.showSnackbar(it)
            repo.limparAviso()
        }
    }

    val e = estado
    // A sessão com o cadastro concluído e ainda sem nome (ex.: a das versões anteriores): "Individual" ou "Bolão N".
    LaunchedEffect(e?.cadastroConcluido) {
        if (e != null && e.cadastroConcluido && !teste && ctx.bolao.sessoes.sessao(sessao)?.nome.isNullOrBlank()) {
            ctx.bolao.sessoes.nomear(sessao, "", e.modo)
        }
    }
    when {
        e == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        // Extinção em andamento: só a tela da extinção, até o fim.
        e.extincao != null -> ExtincaoTela(e)
        !e.cadastroConcluido -> {
            LaunchedEffect(Unit) { aoMudarDeAba(Aba.HOME) }
            CadastroTela(sessao, recomeco)
        }
        // Ao trocar de modo, a navegação recomeça (na aba em que estava).
        else -> key(teste, e.modo) {
            Principal(e, atualizacao, teste, abaInicial, aoMudarDeAba)
        }
    }
}

@Composable
private fun Principal(estado: Estado, atualizacao: AtualizacaoViewModel, teste: Boolean, abaInicial: Aba, aoMudarDeAba: (Aba) -> Unit) {
    val nav = rememberNavController()
    val ctx = LocalContext.current
    val escopo = rememberCoroutineScope()
    var sairDoTeste by remember { mutableStateOf(false) }
    // O contador da barra de cima das abas: as pendências de agora (refeitas a cada minuto, ex.: virada do dia).
    val agora by produceState(LocalDateTime.now()) {
        while (true) {
            delay(60_000)
            value = LocalDateTime.now()
        }
    }
    // Pendências do bolão + avisos dos índices (preço diferente, regras da Caixa que mudaram).
    val avisosIndices by ctx.bolao.indices.avisos.collectAsStateWithLifecycle()
    val pendencias = Pendencias.comAvisosDosIndices(Pendencias.de(estado, agora), avisosIndices)
    // O resumo do Painel de Jogos: cada tipo de pendência com a quantidade.
    val resumo = resumoDasPendencias(estado, pendencias)

    // Ao abrir: confere os sorteios na hora (sem esperar a próxima hora) e os índices, se a agenda pedir.
    LaunchedEffect(Unit) {
        Vigia.rodarAgora(ctx)
        ctx.bolao.indices.atualizar()
    }
    // Com o app aberto (desde a 0.25), a cada minuto: os dados dos Jogos, se a agenda pedir (5 minutos depois do
    // sorteio e de 5 em 5 minutos até o resultado chegar), e o Vigia, de 5 em 5 minutos enquanto alguma aposta
    // espera o resultado ou a apuração (sem depender do despertador, que o celular pode atrasar).
    LaunchedEffect(agora) {
        ctx.bolao.indices.atualizar()
        if (Vigia.devido(estado, agora)) Vigia.rodarAgora(ctx)
    }
    // O despertador da apuração acompanha as apostas (registrar, apurar e descartar mudam a hora de acordar)
    // e os dados dos Jogos (desde a 0.25: a próxima consulta depois de um sorteio).
    val consultasDosJogos by ctx.bolao.indices.consultas.collectAsStateWithLifecycle()
    LaunchedEffect(estado.apostas, consultasDosJogos) { runCatching { Despertador.agendarTodas(ctx) } }
    // O concurso das apostas que ainda não valem (em andamento ou esperando o comprovante) acompanha a Caixa.
    val itens by ctx.bolao.indices.itens.collectAsStateWithLifecycle()
    LaunchedEffect(itens) { atualizarConcursos(ctx, itens) }

    val abas = Aba.entries
    val giram = ABAS_QUE_GIRAM
    val paginas = rememberPagerState(initialPage = giram.size * VOLTAS_DAS_ABAS + giram.indexOf(abaInicial).coerceAtLeast(0)) { giram.size * VOLTAS_DAS_ABAS * 2 }
    /** Vai para a aba [aba] na hora (sem animação), pelo caminho mais curto. */
    suspend fun mostrar(aba: Aba) {
        paginas.scrollToPage(paginaDa(aba, paginas.currentPage))
    }
    val barra = remember { BarraDaTela() }
    // A página da Caixa (desde a 0.31): o mesmo navegador enquanto a sessão está aberta (voltar à tela da Caixa
    // encontra a página onde estava, com a conta aberta); fecha ao trocar de sessão.
    val caixa = remember { NavegadorDaCaixa(ctx.applicationContext) }
    DisposableEffect(caixa) { onDispose { caixa.destruir() } }
    // O deslize para os lados na página do site, com o cadeado aberto (desde a 0.38): a página do site passa o arrasto
    // para as abas, que acompanham o dedo e, ao soltar, vão para a página mais perto (ou a próxima, num deslize rápido).
    var paginaDoComeco by remember { mutableIntStateOf(0) }
    DisposableEffect(caixa, paginas) {
        caixa.aoDeslizar = { fase, valor ->
            when (fase) {
                FaseDoDeslize.COMECO -> paginaDoComeco = paginas.currentPage
                FaseDoDeslize.ARRASTO -> paginas.dispatchRawDelta(-valor)
                FaseDoDeslize.FIM -> escopo.launch {
                    paginas.animateScrollToPage(paginaAoSoltar(paginaDoComeco, paginas.currentPage + paginas.currentPageOffsetFraction, valor))
                }
            }
        }
        onDispose { caixa.aoDeslizar = null }
    }
    // Puxar a página da Caixa para baixo, com ela no alto (desde a 0.44, pedido do usuário: "faça abrir o Painel de Jogos
    // ao empurrar a tela da Caixa pra baixo"): a página passa o puxão para cá, que abre o Painel como nas outras abas. É um
    // puxão à parte do das abas (o das abas continua desligado na Caixa desde a 0.42: no meio da página, puxar rola o site).
    val puxaoDaCaixa = rememberPuxaoAlemDaBorda(vertical = true, noInicio = { nav.navigate(ROTA_PAINEL) { launchSingleTop = true } })
    DisposableEffect(caixa, puxaoDaCaixa) {
        caixa.aoPuxar = { fase, valor ->
            when (fase) {
                FaseDoDeslize.COMECO -> Unit
                FaseDoDeslize.ARRASTO -> {
                    val usado = puxaoDaCaixa.onPreScroll(Offset(0f, valor), NestedScrollSource.UserInput).y
                    val resto = valor - usado
                    if (resto != 0f) puxaoDaCaixa.onPostScroll(Offset.Zero, Offset(0f, resto), NestedScrollSource.UserInput)
                }
                FaseDoDeslize.FIM -> escopo.launch {
                    puxaoDaCaixa.onPreFling(Velocity(0f, valor))
                    puxaoDaCaixa.onPostFling(Velocity.Zero, Velocity.Zero)
                }
            }
        }
        onDispose { caixa.aoPuxar = null }
    }
    // Tocar na aba em que já se está: a lista dela volta ao começo (um contador por aba).
    val toques = remember { mutableStateListOf(*Array(Aba.entries.size) { 0 }) }
    /** Vai para a aba [aba], fechando o que estiver aberto por cima. */
    fun irParaAba(aba: Aba) {
        if (nav.currentBackStackEntry?.destination?.route != ROTA_ABAS) nav.popBackStack(ROTA_ABAS, inclusive = false)
        escopo.launch { mostrar(aba) }
    }

    /** O Painel de Jogos (o ícone da barra de cima ou puxando qualquer aba para baixo): volta para a tela de antes. */
    fun abrirPainel() {
        nav.navigate(ROTA_PAINEL) { launchSingleTop = true }
    }

    // A calculadora (desde a 0.43, o pop-up por cima de tudo; null = fechada). [modalidadeDaCalculadora]: onde ela abre
    // (null = começa escolhendo a modalidade).
    var calculadoraAberta by rememberSaveable { mutableStateOf(false) }
    var modalidadeDaCalculadora by rememberSaveable { mutableStateOf<String?>(null) }
    fun abrirCalculadora(m: Modalidade?) {
        modalidadeDaCalculadora = m?.name
        calculadoraAberta = true
    }
    // O menu lateral dos Jogos (desde a 0.46) e a escolha da modalidade das Estatísticas, que ele abre.
    var menuDosJogos by rememberSaveable { mutableStateOf(false) }
    var escolhendoEstatisticas by rememberSaveable { mutableStateOf(false) }

    // O filtro dos jogos anteriores (desde a 0.48, numa tela própria): recomeça com tudo cada vez que a tela deles é aberta.
    var filtroDosAnteriores by rememberSaveable { mutableStateOf(FiltroDosAnteriores()) }

    // Uma aba (ex.: a pendência "Fazer a aposta de hoje" abre os Jogos) troca de aba; o resto abre por cima.
    fun abrir(r: String) {
        val aba = Aba.entries.firstOrNull { it.rota == r }
        when {
            r.startsWith(PREFIXO_DA_CALCULADORA) -> abrirCalculadora(modalidadeDoPedido(r))
            // A Loteria com o botão "Efetivar apostas" em destaque (a pendência "Apostas não efetivadas"; na 0.45, o menu aberto).
            r == ROTA_EFETIVAR -> {
                irParaAba(Aba.CAIXA)
                caixa.efetivarEmDestaque = true
            }
            aba != null -> irParaAba(aba)
            r in PARA_A_HOME -> irParaAba(Aba.HOME)
            r == "apostar" -> irParaAba(Aba.JOGOS)
            r in PARA_O_PAINEL -> abrirPainel()
            r in PARA_OS_AJUSTES -> irParaAba(Aba.AJUSTES)
            r == ROTA_ANTERIORES -> {
                filtroDosAnteriores = FiltroDosAnteriores()
                nav.navigate(r) { launchSingleTop = true }
            }
            // O Modo de teste saiu dos Ajustes (desde a 0.21): fica na tela das sessões.
            r == "ajustes/teste" -> nav.navigate(ROTA_SESSOES) { launchSingleTop = true }
            else -> nav.navigate(r) { launchSingleTop = true }
        }
    }

    // Notificação tocada: abre a tela correspondente.
    val destino by ctx.bolao.destinoPendente.collectAsStateWithLifecycle()
    LaunchedEffect(destino) {
        destino?.let { d ->
            // O NavHost fica dentro do Scaffold, que só o compõe na hora do layout: ao abrir o app
            // por uma notificação, espera a navegação existir (antes disso o pedido se perdia).
            nav.currentBackStackEntryFlow.first()
            ctx.bolao.destinoPendente.value = null
            runCatching { abrir(d) }
        }
    }

    // Uma vez, logo depois do cadastro: a permissão de notificação (Android 13+) e, em seguida, o
    // pedido para a economia de bateria não pausar o app (a apuração e o aviso do prêmio com o app fechado).
    val prefs = remember { ctx.getSharedPreferences("app", Context.MODE_PRIVATE) }
    fun pedirBateria() {
        if (android.os.Build.FINGERPRINT == "robolectric") return
        if (!prefs.getBoolean("pediu_bateria", false) && !SegundoPlano.bateriaLivre(ctx)) {
            prefs.edit().putBoolean("pediu_bateria", true).apply()
            SegundoPlano.pedirBateriaLivre(ctx)
        }
    }
    val pedirPermissao = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) Vigia.rodarAgora(ctx)
        pedirBateria()
    }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 && !Notificador.permitido(ctx) && !prefs.getBoolean("pediu_notificacao", false)) {
            prefs.edit().putBoolean("pediu_notificacao", true).apply()
            pedirPermissao.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            pedirBateria()
        }
    }

    val entrada by nav.currentBackStackEntryAsState()
    val rota = entrada?.destination?.route ?: ROTA_ABAS
    val ehAba = rota == ROTA_ABAS
    val abaAtual = abaDa(paginas.currentPage)
    // A tela da Caixa (de novo uma página entre os Jogos e os Ajustes, desde a 0.38): com o teclado aberto, a barra de
    // baixo some.
    val naCaixa = ehAba && abaAtual == Aba.CAIXA
    val tecladoNaCaixa = naCaixa && tecladoAberto()
    // A Loteria parada há 1 minuto ou mais volta para a página inicial do site quando aparece de novo (desde a 0.45): ao entrar
    // na aba e ao voltar ao app com ela aberta. Fora dela, o menu do app fecha.
    LaunchedEffect(naCaixa) {
        if (naCaixa) {
            caixa.aoAparecer()
        } else {
            caixa.fecharMenu()
            caixa.efetivarEmDestaque = false
        }
    }
    // Fora dos Jogos, o menu lateral deles fecha.
    val nosJogos = ehAba && abaAtual == Aba.JOGOS
    LaunchedEffect(nosJogos) { if (!nosJogos) menuDosJogos = false }
    val naCaixaAgora by rememberUpdatedState(naCaixa)
    val ciclo = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(ciclo, caixa) {
        val observador = androidx.lifecycle.LifecycleEventObserver { _, ev ->
            if (ev == androidx.lifecycle.Lifecycle.Event.ON_RESUME && naCaixaAgora) caixa.aoAparecer()
        }
        ciclo.lifecycle.addObserver(observador)
        onDispose { ciclo.lifecycle.removeObserver(observador) }
    }
    // A ação que a tela de cima pôs na barra (o "Detalhes →" da página do jogo).
    val acao = barra.acao?.takeIf { !ehAba && it.dono === entrada }
    /** O título da tela [r] (na barra de cima). */
    fun tituloDa(r: String, e: NavBackStackEntry?): String = when (r) {
        ROTA_ABAS -> abaAtual.titulo
        ROTA_FILTRO -> "Filtrar"
        ROTA_COMPROVANTES -> "Comprovantes"
        ROTA_PAINEL -> "Painel de Jogos"
        ROTA_FAVORITOS -> TITULO_FAVORITOS
        ROTA_ANTERIORES -> TITULO_ANTERIORES
        ROTA_FILTRO_ANTERIORES -> "Filtrar"
        ROTA_EM_ANDAMENTO -> TITULO_EM_ANDAMENTO
        PADRAO_RASCUNHOS -> TITULO_RASCUNHOS
        ROTA_SESSOES -> TITULO_SESSOES
        ROTA_SECAO_AJUSTES -> SecaoAjuste.de(e?.arguments?.getString("secao"))?.titulo(estado.individual) ?: "Ajustes"
        "aporte" -> "Aporte"
        "rateio" -> "Rateio"
        "extrato", "extrato/{mes}" -> "Extrato"
        "comprovante/{id}" -> "Comprovante"
        // A página do jogo, com o volante ou a aposta aberta: sem título (até a 0.21, "← Voltar"); sai-se
        // deslizando o dedo, puxando para baixo ou pelo voltar do celular.
        in ROTAS_DO_JOGO -> ""
        "saldo" -> "Saldo"
        "integridade" -> "Verificar integridade"
        ROTA_INDICES -> "Indicadores"
        ROTA_ESTATISTICAS -> TITULO_ESTATISTICAS
        else -> ""
    }

    val titulo = acao?.titulo ?: tituloDa(rota, entrada)

    // A rolagem da Home recomeça quando se vai para outra aba.
    var visitaDaHome by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(paginas.currentPage) { if (abaAtual != Aba.HOME) visitaDaHome++ }

    // Toda vez que se entra nos Jogos (pela barra, deslizando ou voltando de um jogo): a agenda dos sorteios
    // decide se precisa consultar a Caixa (desde a 0.20, os dados valem até o próximo sorteio).
    val abaAssentada = abaDa(paginas.settledPage)
    LaunchedEffect(ehAba, abaAssentada) { if (ehAba && abaAssentada == Aba.JOGOS) ctx.bolao.indices.atualizarAoEntrar() }
    LaunchedEffect(abaAssentada) { aoMudarDeAba(abaAssentada) }

    // O filtro do Histórico (tela "Filtrar"): começa no padrão (todos os tipos no mês atual) e volta a
    // ele sozinho ao trocar de tela; só o "Filtrar" e as telas que se abrem puxando para baixo o mantêm.
    var filtro by rememberSaveable(stateSaver = FiltroHome.Saver) { mutableStateOf(FiltroHome.padrao(LocalDate.now())) }
    val naHome = ehAba && abaAssentada == Aba.HOME
    LaunchedEffect(naHome, rota) {
        if (!naHome && rota !in MANTEM_O_FILTRO) filtro = FiltroHome.padrao(LocalDate.now())
    }

    // O contador vermelho do ícone do Painel de Jogos: as pendências.
    val noContador = quantasPendencias(resumo)
    // As sessões: o nome da sessão em uso aparece embaixo do título quando há mais de uma.
    val listaDeSessoes by ctx.bolao.sessoes.lista.collectAsStateWithLifecycle()
    val variasSessoes = listaDeSessoes.count { it.nome.isNotBlank() } > 1
    val nomeDaSessao = ctx.bolao.sessoes.nome(ctx.bolao.repo.sessao)

    // O Painel de Jogos abre com as cores próprias (azul-marinho e dourado, como o ícone): o esquema
    // muda só enquanto ele está na tela (a barra do título e o fundo também).
    // Desde a 0.29, também os jogos favoritos (que abrem pelo Painel, com a mesma disposição), desde a 0.47, os anteriores e, desde a 0.48,
    // o filtro deles e os jogos em andamento.
    val doPainel = rota in setOf(ROTA_PAINEL, ROTA_FAVORITOS, ROTA_ANTERIORES, ROTA_FILTRO_ANTERIORES, ROTA_EM_ANDAMENTO)
    val esquema = MaterialTheme.colorScheme
    val escuro = isSystemInDarkTheme()
    val cores = remember(esquema, doPainel, escuro) { if (doPainel) coresDoPainel(esquema, escuro) else esquema }

    CompositionLocalProvider(LocalBarraDaTela provides barra) {
    MaterialTheme(colorScheme = cores) {
    Box(Modifier.fillMaxSize()) {
    Scaffold(
        topBar = {
            Column {
                BarraTitulo(
                    titulo,
                    // Com mais de uma sessão, o nome da sessão em uso embaixo do título das abas (desde a 0.21).
                    subtitulo = nomeDaSessao.takeIf { ehAba && variasSessoes && !teste },
                    tituloVolta = rota in ROTAS_DO_JOGO,
                    corTitulo = if (doPainel) MaterialTheme.colorScheme.primary else Color.Unspecified,
                    antesDoTitulo = if (rota == ROTA_PAINEL) {
                        { IconeDoPainel(32.dp) }
                    } else {
                        null
                    },
                    aoVoltar = when {
                        ehAba || rota in SEM_SETA -> null
                        acao?.aoVoltar != null -> acao.aoVoltar
                        // A página do jogo não tem mais o "← Voltar" (desde a 0.22): só o "← Aposta" dos Detalhes.
                        rota in ROTAS_DO_JOGO -> null
                        else -> {
                            { nav.popBackStack(); Unit }
                        }
                    },
                    acoes = {
                        // Nas abas: o "Alternar sessão" (desde a 0.21) e o ícone do Painel de Jogos (com as pendências), à direita do título.
                        // Os mesmos dois em todas (desde a 0.46, pedido do usuário): a calculadora foi para o menu lateral dos Jogos e o
                        // recarregar da Loteria, só no menu dela.
                        if (ehAba) {
                            BotaoDaSessao { nav.navigate(ROTA_SESSOES) { launchSingleTop = true } }
                            BotaoDoPainel(noContador) { abrirPainel() }
                        }
                        // O "Detalhes →" da página do jogo (nos Detalhes, o "Voltar →"), na mesma cor e letra do título.
                        acao?.botao?.let { rotulo ->
                            val cor = MaterialTheme.colorScheme.onSurface
                            TextButton(onClick = acao.aoTocarBotao, colors = ButtonDefaults.textButtonColors(contentColor = cor)) {
                                Text(rotulo, fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold, color = cor, maxLines = 1)
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, tint = cor, modifier = Modifier.size(28.dp))
                            }
                        }
                    },
                )
                if (teste) FaixaModoTeste(aoSair = { sairDoTeste = true })
            }
        },
        bottomBar = {
            if (ehAba && !tecladoNaCaixa) {
                // Azul-noite do ícone, com a aba escolhida em dourado.
                val coresDaBarra = NavigationBarItemDefaults.colors(
                    selectedIconColor = Barra.escolhida,
                    selectedTextColor = Barra.escolhida,
                    unselectedIconColor = Barra.outras(),
                    unselectedTextColor = Barra.outras(),
                    indicatorColor = Color.Transparent,
                )
                NavigationBar(containerColor = Barra.fundo(), contentColor = Barra.outras()) {
                    abas.forEachIndexed { i, aba ->
                        val escolhida = abaAtual == aba
                        NavigationBarItem(
                            selected = escolhida,
                            onClick = {
                                when {
                                    // Já na Caixa: a página volta ao começo.
                                    abaAtual == aba && aba == Aba.CAIXA -> caixa.paraOTopo()
                                    // Já nesta aba: a lista volta ao começo.
                                    abaAtual == aba -> toques[i]++
                                    else -> {
                                        // Saindo da Caixa pelo botão de outra tela, o cadeado se abre (desde a 0.44, pedido do usuário).
                                        if (abaAtual == Aba.CAIXA) caixa.abrirCadeado()
                                        escopo.launch { mostrar(aba) }
                                    }
                                }
                            },
                            // Poucos botões: os ícones maiores, para ficarem mais visíveis.
                            icon = { Icon(if (escolhida) aba.iconeEscolhido else aba.icone, contentDescription = null, modifier = Modifier.size(ICONE_DA_ABA)) },
                            label = {
                                Text(
                                    aba.rotulo,
                                    fontSize = 12.5.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    fontWeight = if (escolhida) FontWeight.Bold else FontWeight.Normal,
                                )
                            },
                            colors = coresDaBarra,
                        )
                    }
                }
            }
        },
        // Os avisos (registrado, descartado...) ficam no alto da tela desde a 0.29, logo abaixo da barra do título
        // (até a 0.28, no rodapé): ver o SnackbarHost em cima do NavHost.
        // Nas abas a barra de baixo já cuida da margem do sistema; nas outras telas, o conteúdo cuida.
        contentWindowInsets = if (ehAba) WindowInsets(0, 0, 0, 0) else WindowInsets.navigationBars,
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
        // Troca de tela instantânea, sem o esmaecer (fade) padrão da navegação.
        NavHost(
            nav,
            startDestination = ROTA_ABAS,
            modifier = Modifier.fillMaxSize(),
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None },
        ) {
            // As abas: Home, Jogos e Ajustes, uma do lado da outra (deslizar o dedo troca de aba), e a Caixa por cima delas.
            composable(ROTA_ABAS) {
                // O voltar do celular numa página que não é a Home volta para a Home; na Caixa, antes, as páginas de
                // antes do site.
                // Com o menu lateral aberto (nos Jogos ou na Loteria), o voltar só fecha o menu (desde a 0.46).
                BackHandler(enabled = abaAtual != Aba.HOME) {
                    when {
                        abaAtual == Aba.JOGOS && menuDosJogos -> menuDosJogos = false
                        abaAtual == Aba.CAIXA && caixa.menuAberto -> caixa.fecharMenu()
                        abaAtual != Aba.CAIXA || !caixa.voltar() -> escopo.launch { mostrar(Aba.HOME) }
                    }
                }
                // Puxar qualquer aba para baixo (do alto da lista) abre o Painel de Jogos (até a 0.16, as
                // Notificações). Para os lados, as abas giram (da Home para a direita, os Ajustes). Desde a 0.42, menos
                // na Caixa (pedido do usuário: "ao arrastar a página das Loterias Caixa para baixo abre o Painel de
                // Jogos"): lá, puxar para baixo é do site.
                val puxaoVertical = rememberPuxaoAlemDaBorda(
                    vertical = true,
                    noInicio = { abrirPainel() }.takeIf { abaDa(paginas.settledPage) != Aba.CAIXA && abaAtual != Aba.CAIXA },
                )
                Box(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().nestedScroll(puxaoVertical)) {
                    HorizontalPager(
                        state = paginas,
                        flingBehavior = soltarDasPaginas(paginas),
                        modifier = Modifier
                            .fillMaxSize()
                            .acompanharPuxao(puxaoVertical),
                    ) { pagina ->
                        val aba = abaDa(pagina)
                        when (aba) {
                            Aba.HOME -> HomeTela(
                                estado, visitaDaHome, filtro = filtro, abrir = ::abrir, apostar = { irParaAba(Aba.JOGOS) },
                                paraOTopo = toques[aba.ordinal],
                            )
                            Aba.JOGOS -> JogosTela(
                                estado,
                                abrirModalidade = { abrir("modalidade/${it.name}") },
                                abrirDetalhes = { abrir("detalhes/${it.name}") },
                                paraOTopo = toques[aba.ordinal],
                                abrirIndices = { abrir(ROTA_INDICES) },
                                abrirEspecial = { esp, detalhes -> abrir("especial/${esp.modalidade.name}/${esp.concurso}?detalhes=$detalhes") },
                                menuAberto = menuDosJogos,
                                aoMudarMenu = { menuDosJogos = it },
                                abrirCalculadora = { abrirCalculadora(null) },
                                abrirEstatisticas = { escolhendoEstatisticas = true },
                            )
                            Aba.AJUSTES -> AjustesTela(estado, atualizacao, abrir = ::abrir, paraOTopo = toques[aba.ordinal])
                            // A Caixa (de novo uma página da roda, desde a 0.38): a página do site fica na camada fixa
                            // (PaginaFixaDaCaixa), no lugar que esta tela reserva, e anda junto com as abas.
                            Aba.CAIXA -> CaixaTela(estado, caixa)
                        }
                    }
                    IndicadorDoPuxao(
                        puxaoVertical, puxando = "Painel de Jogos", pronto = "Painel de Jogos", icone = Icones.Painel,
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 14.dp),
                    )
                }
                }
            }
            // Todas as telas por cima das abas voltam puxando para baixo (do alto da lista): o aviso diz
            // "Sair" (desde a 0.19; antes, "Voltar" e o nome da tela de baixo). Muitas também fecham
            // deslizando o dedo para os lados.
            composable(ROTA_FILTRO) { e ->
                TelaDeCima(nav, e) { FiltroTela(estado, filtro, mudar = { filtro = it }, aoFechar = { fechar(nav, e) }) }
            }
            // Comprovantes (as pendências do resumo do Painel de Jogos): voltam para a tela de antes.
            composable(ROTA_COMPROVANTES) { e ->
                // A leitura dos comprovantes continua mesmo fechando a tela: o modelo fica com as abas.
                val dono = remember(e) { nav.getBackStackEntry(ROTA_ABAS) }
                TelaDeCima(nav, e) {
                    Box(Modifier.fillMaxSize().deslizarParaFechar { fechar(nav, e) }) {
                        ComprovantesTela(estado, abrir = ::abrir, vm = viewModel(dono))
                    }
                }
            }
            // Painel de Jogos, com o resumo das pendências (o ícone da barra de cima, ou puxando qualquer aba para baixo).
            composable(ROTA_PAINEL) { e ->
                TelaDeCima(nav, e) {
                    Box(Modifier.fillMaxSize().deslizarParaFechar { fechar(nav, e) }) {
                        PainelDeJogosTela(estado, resumo, abrir = ::abrir)
                    }
                }
            }
            // Os rascunhos (desde a 0.44, a linha "Rascunhos" do Painel; até a 0.43, "Apostas não registradas", que abria o
            // primeiro deles): a lista, com o "Registrar em lote". Fecham como o Painel. Desde a 0.45 com o filtro da modalidade
            // (o atalho da página do jogo passa a modalidade; pelo Painel, todas).
            composable(
                PADRAO_RASCUNHOS,
                arguments = listOf(navArgument("modalidade") { type = NavType.StringType; nullable = true; defaultValue = null }),
            ) { e ->
                val m = e.arguments?.getString("modalidade")?.let { n -> runCatching { Modalidade.valueOf(n) }.getOrNull() }
                TelaDeCima(nav, e) {
                    Box(Modifier.fillMaxSize().deslizarParaFechar { fechar(nav, e) }) { RascunhosTela(estado, abrir = ::abrir, modalidadeInicial = m) }
                }
            }
            // Os jogos favoritos (desde a 0.29, o botão embaixo de "MEUS JOGOS" no Painel): fecham como o Painel.
            composable(ROTA_FAVORITOS) { e ->
                TelaDeCima(nav, e) {
                    Box(Modifier.fillMaxSize().deslizarParaFechar { fechar(nav, e) }) { FavoritosTela(estado) }
                }
            }
            // Os jogos anteriores (desde a 0.47, o botão do Painel depois dos favoritos): fecham como o Painel.
            composable(ROTA_ANTERIORES) { e ->
                TelaDeCima(nav, e) {
                    Box(Modifier.fillMaxSize().deslizarParaFechar { fechar(nav, e) }) {
                        JogosAnterioresTela(estado, filtroDosAnteriores, abrir = ::abrir)
                    }
                }
            }
            // O "Filtrar" dos jogos anteriores (desde a 0.48), como o do Histórico.
            composable(ROTA_FILTRO_ANTERIORES) { e ->
                TelaDeCima(nav, e) {
                    FiltroDosAnterioresTela(estado, filtroDosAnteriores, mudar = { filtroDosAnteriores = it }, aoFechar = { fechar(nav, e) })
                }
            }
            // Os jogos em andamento (desde a 0.48, o botão do Painel; antes, soltos no próprio Painel): fecham como ele.
            composable(ROTA_EM_ANDAMENTO) { e ->
                TelaDeCima(nav, e) {
                    Box(Modifier.fillMaxSize().deslizarParaFechar { fechar(nav, e) }) {
                        JogosEmAndamentoTela(estado, abrir = ::abrir, apostar = { irParaAba(Aba.JOGOS) })
                    }
                }
            }
            // As sessões (o "Alternar sessão" da barra de cima, desde a 0.21): puxar para baixo ou deslizar para os
            // lados sai; desde a 0.23, tocar na sessão em uso também.
            composable(ROTA_SESSOES) { e ->
                TelaDeCima(nav, e) {
                    Box(Modifier.fillMaxSize().deslizarParaFechar { fechar(nav, e) }) {
                        SessoesTela(abrir = ::abrir, aoVoltar = { fechar(nav, e) })
                    }
                }
            }
            // O Saldo atual (tocar no quadro do saldo): deslizar o dedo para qualquer lado volta para a Home.
            composable("saldo") { e ->
                TelaDeCima(nav, e, aoVoltar = { irParaAba(Aba.HOME) }) {
                    Box(Modifier.fillMaxSize().deslizarParaFechar { irParaAba(Aba.HOME) }) { SaldoTela(estado) }
                }
            }
            // Como é o cálculo do k1 e do k2 (tocar na Legenda dos Jogos).
            composable(ROTA_INDICES) { e ->
                TelaDeCima(nav, e) { Box(Modifier.fillMaxSize().deslizarParaFechar { fechar(nav, e) }) { IndicesTela() } }
            }
            // As Estatísticas do jogo (desde a 0.46, pelo menu lateral dos Jogos): os Concursos notáveis e os Prêmios típicos.
            composable(
                ROTA_ESTATISTICAS,
                arguments = listOf(
                    navArgument("especial") { type = NavType.IntType; defaultValue = 0 },
                    navArgument("concurso") { type = NavType.IntType; defaultValue = 0 },
                ),
            ) { e ->
                val m = runCatching { Modalidade.valueOf(e.arguments?.getString("nome").orEmpty()) }.getOrNull()
                TelaDeCima(nav, e) {
                    Box(Modifier.fillMaxSize().deslizarParaFechar { fechar(nav, e) }) {
                        if (m != null) EstatisticasTela(m, e.arguments?.getInt("especial"), e.arguments?.getInt("concurso"))
                    }
                }
            }
            composable("integridade") { e ->
                TelaDeCima(nav, e) { Box(Modifier.fillMaxSize().deslizarParaFechar { fechar(nav, e) }) { IntegridadeTela(estado) } }
            }
            // Cada item do menu dos Ajustes que tem tela própria.
            composable(ROTA_SECAO_AJUSTES) { e ->
                val secao = SecaoAjuste.de(e.arguments?.getString("secao"))
                TelaDeCima(nav, e) {
                    Box(Modifier.fillMaxSize().deslizarParaFechar { fechar(nav, e) }) {
                        if (secao != null) AjustesSecaoTela(estado, secao, atualizacao, abrir = ::abrir)
                    }
                }
            }
            composable("aporte") { e ->
                TelaDeCima(nav, e) { Box(Modifier.fillMaxSize().deslizarParaFechar { fechar(nav, e) }) { AporteTela(estado) } }
            }
            composable("rateio") { e ->
                TelaDeCima(nav, e) { Box(Modifier.fillMaxSize().deslizarParaFechar { fechar(nav, e) }) { RateioTela(estado, abrir = ::abrir) } }
            }
            composable("extrato") { e ->
                TelaDeCima(nav, e) { Box(Modifier.fillMaxSize().deslizarParaFechar { fechar(nav, e) }) { ExtratoTela(estado) } }
            }
            composable("extrato/{mes}") { e ->
                val mes = runCatching { YearMonth.parse(e.arguments?.getString("mes").orEmpty()) }.getOrNull()
                TelaDeCima(nav, e) {
                    Box(Modifier.fillMaxSize().deslizarParaFechar { fechar(nav, e) }) { ExtratoTela(estado, mesInicial = mes) }
                }
            }
            composable("comprovante/{id}") { e ->
                TelaDeCima(nav, e) { ComprovanteTela(estado, e.arguments?.getString("id").orEmpty()) }
            }
            // A página do jogo: o volante (a aposta em andamento da modalidade ou uma nova).
            composable("modalidade/{nome}") { e ->
                val m = runCatching { Modalidade.valueOf(e.arguments?.getString("nome").orEmpty()) }.getOrNull()
                TelaDeCima(nav, e) {
                    if (m != null) ModalidadeTela(estado, m, aoSair = { fechar(nav, e) }, abrir = ::abrir)
                }
            }
            // Segurar a modalidade em Jogos: a página do jogo já nos Detalhes.
            composable("detalhes/{nome}") { e ->
                val m = runCatching { Modalidade.valueOf(e.arguments?.getString("nome").orEmpty()) }.getOrNull()
                TelaDeCima(nav, e) {
                    if (m != null) ModalidadeTela(estado, m, aoSair = { fechar(nav, e) }, abrir = ::abrir, detalhes = true)
                }
            }
            // Um concurso especial (desde a 0.27): a página do jogo com o volante só dele.
            composable(
                ROTA_ESPECIAL,
                arguments = listOf(navArgument("detalhes") { type = NavType.BoolType; defaultValue = false }),
            ) { e ->
                val m = runCatching { Modalidade.valueOf(e.arguments?.getString("nome").orEmpty()) }.getOrNull()
                val concurso = e.arguments?.getString("concurso")?.toIntOrNull()
                TelaDeCima(nav, e) {
                    if (m != null && concurso != null) {
                        ModalidadeTela(
                            estado, m, aoSair = { fechar(nav, e) }, abrir = ::abrir,
                            detalhes = e.arguments?.getBoolean("detalhes") == true, especial = concurso,
                        )
                    }
                }
            }
            // Endereço antigo da aposta nova: a página do jogo.
            composable("nova/{nome}") { e ->
                val m = runCatching { Modalidade.valueOf(e.arguments?.getString("nome").orEmpty()) }.getOrNull()
                TelaDeCima(nav, e) {
                    if (m != null) ModalidadeTela(estado, m, aoSair = { fechar(nav, e) }, abrir = ::abrir)
                }
            }
            // Uma aposta (do Histórico ou de um aviso): a página do jogo dela, com a aposta no lugar do volante.
            composable("aposta/{id}") { e ->
                TelaDeCima(nav, e) { PaginaDaAposta(estado, e.arguments?.getString("id").orEmpty(), ::abrir) { fechar(nav, e) } }
            }
            // A apuração fica na aposta (avisos antigos ainda podem abrir este endereço).
            composable("apuracao/{id}") { e ->
                TelaDeCima(nav, e) { PaginaDaAposta(estado, e.arguments?.getString("id").orEmpty(), ::abrir) { fechar(nav, e) } }
            }
        }
        // A página da Caixa congelada (desde a 0.33): o site numa camada por cima das abas, presa à janela (a tela da Caixa
        // só reserva o lugar); com a Caixa fechada, ou com outra tela por cima, fica de lado.
        PaginaFixaDaCaixa(caixa, puxaoDaCaixa) {
            // Onde a página da Caixa está agora, em páginas (0 = na tela; 1 = uma tela à direita); longe, null.
            if (!ehAba) {
                null
            } else {
                val agora = paginas.currentPage + paginas.currentPageOffsetFraction
                val d = paginaDa(Aba.CAIXA, paginas.currentPage) - agora
                d.takeIf { kotlin.math.abs(it) < 1f }
            }
        }
        // Os avisos no alto da tela (desde a 0.29).
        SnackbarHost(LocalAvisos.current, Modifier.align(Alignment.TopCenter))
        }
    }
    // A calculadora (desde a 0.43): o pop-up por cima de tudo, também das barras de cima e de baixo.
    AnimatedVisibility(
        visible = calculadoraAberta,
        enter = fadeIn() + slideInVertically { it / 3 },
        exit = fadeOut() + slideOutVertically { it / 3 },
    ) {
        val inicial = modalidadeDaCalculadora?.let { n -> Modalidade.entries.firstOrNull { it.name == n } }
        CalculadoraPopup(estado, inicial, aoFechar = { calculadoraAberta = false })
    }
    // A escolha da modalidade das Estatísticas (desde a 0.46), um pop-up como o da calculadora.
    AnimatedVisibility(
        visible = escolhendoEstatisticas,
        enter = fadeIn() + slideInVertically { it / 3 },
        exit = fadeOut() + slideOutVertically { it / 3 },
    ) {
        EscolhaDasEstatisticas(
            aoEscolher = { o ->
                escolhendoEstatisticas = false
                abrir(rotaDasEstatisticas(o.modalidade, o.especial?.concurso, null))
            },
            aoFechar = { escolhendoEstatisticas = false },
        )
    }
    }
    }
    }

    if (sairDoTeste) DialogoSairDoTeste(aoFechar = { sairDoTeste = false })

    // O prêmio principal tocando com o app aberto: o "Parar o toque" também aqui.
    val tocando by Toque.tocando.collectAsStateWithLifecycle()
    if (tocando == Toque.Origem.PREMIO) {
        AlertDialog(
            onDismissRequest = { Toque.parar() },
            icon = { Icon(Icons.Filled.Notifications, contentDescription = null, tint = AmareloSino) },
            title = { Text("Prêmio principal!") },
            text = { Text("Uma aposta acertou o prêmio principal. Veja no Histórico.") },
            confirmButton = { TextButton(onClick = { Toque.parar() }) { Text("Parar o toque") } },
        )
    }
}

/**
 * As apostas que ainda não valem (em andamento, ou registradas esperando o comprovante depois do
 * sorteio do concurso delas) passam para o concurso que a Caixa está recebendo agora.
 */
private suspend fun atualizarConcursos(ctx: Context, itens: Map<Modalidade, Indices.Item>) {
    val proximos = Operacoes.proximosConcursos(itens)
    if (proximos.isEmpty()) return
    val repo = ctx.bolao.repo
    var mudadas: List<Pair<Aposta, Aposta>> = emptyList()
    var excluidos: List<Aposta> = emptyList()
    runCatching {
        repo.atualizar { e ->
            // O rascunho do concurso que já foi sorteado sai antes (desde a 0.46 sempre; na 0.44 e na 0.45, um parâmetro).
            val (semVencidos, fora) = Operacoes.excluirRascunhosVencidos(e, proximos)
            excluidos = fora
            val (novo, lista) = Operacoes.atualizarConcursos(semVencidos, proximos)
            mudadas = lista
            // O preço do concurso novo (desde a 0.44: a Quina Friday teve outro preço).
            Operacoes.corrigirPrecos(novo)
        }
    }
    if (excluidos.isNotEmpty()) repo.avisar(avisoDosRascunhosExcluidos(excluidos))
    mudadas.firstOrNull()?.let { (antes, depois) ->
        val outras = if (mudadas.size > 1) " (e mais ${mudadas.size - 1})" else ""
        repo.avisar("O concurso ${antes.concurso} da ${antes.modalidade.nome} já foi sorteado: a aposta passou para o ${depois.concurso}$outras.")
    }
}

/** O aviso dos rascunhos excluídos sozinhos (desde a 0.44): "Rascunho da Quina excluído: o concurso 7172 já foi sorteado." */
fun avisoDosRascunhosExcluidos(excluidos: List<Aposta>): String {
    val a = excluidos.first()
    return if (excluidos.size == 1) {
        "Rascunho da ${a.modalidade.nome} excluído: o concurso ${a.concurso} já foi sorteado."
    } else {
        "${excluidos.size} rascunhos excluídos: os concursos deles já foram sorteados."
    }
}

/**
 * Uma tela por cima das abas: puxar para baixo (do alto da lista) volta ([aoVoltar]; sem ele, fecha a
 * tela), com o aviso "Sair".
 */
@Composable
private fun TelaDeCima(
    nav: NavHostController,
    entrada: NavBackStackEntry,
    aoVoltar: (() -> Unit)? = null,
    conteudo: @Composable () -> Unit,
) {
    PuxarParaVoltar(aoVoltar ?: { fechar(nav, entrada) }, conteudo = conteudo)
}

/** Fecha a tela [entrada], só se ela ainda for a de cima (nunca fecha outra por engano). */
private fun fechar(nav: NavHostController, entrada: NavBackStackEntry) {
    if (nav.currentBackStackEntry?.id == entrada.id) nav.popBackStack()
}

/** A página do jogo de uma aposta (registrada ou em andamento). */
@Composable
private fun PaginaDaAposta(estado: Estado, id: String, abrir: (String) -> Unit, aoSair: () -> Unit) {
    // O jogo de quando a página abriu: a aposta em andamento registrada aqui (e depois descartada nos Comprovantes)
    // não fecha o volante, que continua na página (desde a 0.25).
    val m = remember(id) { estado.apostas.firstOrNull { it.id == id }?.modalidade }
    if (m == null) {
        Box(Modifier.fillMaxSize().padding(24.dp)) { Text("Esta aposta não existe mais.") }
    } else {
        ModalidadeTela(estado, m, aoSair = aoSair, apostaId = id, abrir = abrir)
    }
}

/** Tamanho dos ícones da barra de baixo (as 4 abas, com a Caixa; o padrão é 24dp). */
private val ICONE_DA_ABA = 31.dp

/** Tamanho do ícone do Painel de Jogos na barra de cima (até a 0.17, a bola de 38dp; até a 0.16, um bilhete e o sino). */
private val TAMANHO_DO_ICONE = 38.dp

/**
 * O ícone do Painel de Jogos (na barra de cima das abas): o quadrado azul-marinho com o painel dourado
 * e, no canto, o contador vermelho das pendências.
 */
@Composable
private fun BotaoDoPainel(pendencias: Int, aoTocar: () -> Unit) {
    IconButton(onClick = aoTocar, modifier = Modifier.size(58.dp).semantics(mergeDescendants = true) { contentDescription = "Painel de Jogos" }) {
        BadgedBox(badge = {
            if (pendencias > 0) {
                Badge(
                    containerColor = Barra.contador,
                    contentColor = Color.White,
                    modifier = Modifier.border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
                ) {
                    Text(if (pendencias > 99) "99+" else pendencias.toString(), fontWeight = FontWeight.Bold)
                }
            }
        }) {
            IconeDoPainel(TAMANHO_DO_ICONE)
        }
    }
}
