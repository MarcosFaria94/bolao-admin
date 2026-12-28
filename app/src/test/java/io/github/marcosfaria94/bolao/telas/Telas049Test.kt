package io.github.marcosfaria94.bolao.telas

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import io.github.marcosfaria94.bolao.BolaoApp
import io.github.marcosfaria94.bolao.data.DadosDeExemplo
import io.github.marcosfaria94.bolao.data.Modo
import io.github.marcosfaria94.bolao.data.Operacoes
import io.github.marcosfaria94.bolao.domain.Modalidade
import io.github.marcosfaria94.bolao.ui.AppRaiz
import io.github.marcosfaria94.bolao.ui.aposta.novaAposta
import io.github.marcosfaria94.bolao.ui.comum.Animacoes
import io.github.marcosfaria94.bolao.ui.painel.anterioresDoFiltro
import io.github.marcosfaria94.bolao.ui.painel.FiltroDosAnteriores
import io.github.marcosfaria94.bolao.ui.painel.concursosAnteriores
import io.github.marcosfaria94.bolao.ui.painel.concursosDeCadaJogo
import io.github.marcosfaria94.bolao.ui.painel.jogosAnteriores
import io.github.marcosfaria94.bolao.ui.tema.BolaoTema
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.performTouchInput
import io.github.marcosfaria94.bolao.data.Estado
import io.github.marcosfaria94.bolao.data.Indices
import io.github.marcosfaria94.bolao.domain.Concurso
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId

/** TEMPORÁRIO (branch temp-telas): os toques e as fotos da 0.48, no tamanho do celular do usuário. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w380dp-h845dp-night-xhdpi")
class Telas049Test {
    @get:Rule
    val regra = createAndroidComposeRule<ComponentActivity>()
    private val app get() = RuntimeEnvironment.getApplication() as BolaoApp
    private val hoje = LocalDate.now()

    @Before
    fun antes() { Animacoes.ligadas = false }

    private fun esperar() = repeat(6) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(200))
        regra.waitForIdle()
    }

    private fun fecharAvisos() = repeat(3) {
        val avisos = regra.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.Dismiss))
        if (avisos.fetchSemanticsNodes().isNotEmpty()) { avisos[0].performSemanticsAction(SemanticsActions.Dismiss); esperar() }
    }

    /** Todas as janelas (o menu e a confirmação são janelas à parte), uma por cima da outra. */
    @Suppress("UNCHECKED_CAST")
    private fun foto(nome: String) {
        val g = Class.forName("android.view.WindowManagerGlobal")
        val inst = g.getMethod("getInstance").invoke(null)
        val vistas = g.getDeclaredField("mViews").apply { isAccessible = true }.get(inst) as List<View>
        val base = vistas.first()
        val bmp = Bitmap.createBitmap(base.width, base.height, Bitmap.Config.ARGB_8888)
        val tela = Canvas(bmp)
        regra.activityRule.scenario.onActivity {
            vistas.filter { it.isShown || it === base }.forEach { v ->
                val lp = v.layoutParams as android.view.WindowManager.LayoutParams
                val menu = v !== base && lp.type != android.view.WindowManager.LayoutParams.TYPE_APPLICATION
                println("ANTERIORES janela $nome ${v.javaClass.simpleName} ${v.width}x${v.height} tipo=${lp.type} x=${lp.x} y=${lp.y}")
                tela.save()
                if (v !== base) {
                    if (menu) tela.translate(lp.x.toFloat(), lp.y.toFloat())
                    else { tela.drawColor(0x99000000.toInt()); tela.translate((base.width - v.width) / 2f, (base.height - v.height) / 2f) }
                }
                v.draw(tela)
                tela.restore()
            }
        }
        val pasta = File("build/telas").apply { mkdirs() }
        File(pasta, "$nome.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** Os dados da Caixa de mentira: o próximo concurso de cada modalidade do exemplo. */
    @Suppress("UNCHECKED_CAST")
    private fun proximos(e: Estado) {
        val f = Indices::class.java.getDeclaredField("_itens").apply { isAccessible = true }
        val fluxo = f.get(app.indices) as MutableStateFlow<Map<Modalidade, Indices.Item>>
        fluxo.value = e.apostas.groupBy { it.modalidade }.mapValues { (m, l) ->
            val n = l.maxOf { it.concurso } + 1
            Indices.Item(m, Concurso(m, n - 1, hoje.minusDays(1), (1..6).toList(), proximoNumero = n, proximaData = hoje.plusDays(2), premioEstimadoProximo = 500_000_000), null, null)
        }
    }

    private fun voltar() {
        regra.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        esperar()
    }

    private fun topo(t: String) = regra.onNodeWithText(t).fetchSemanticsNode().boundsInRoot.top

    private fun percorrer(s: String) {
        runBlocking {
            app.repo.atualizar {
                val agora = System.currentTimeMillis()
                var x = DadosDeExemplo.gerar(hoje, agora, ZoneId.systemDefault(), semente = 7, modo = Modo.BOLAO)
                listOf(Modalidade.MEGA_SENA to listOf(4, 9, 13, 21, 27, 33), Modalidade.QUINA to listOf(25, 41, 44, 63, 72)).forEachIndexed { i, (m, n) ->
                    x = Operacoes.salvarRascunho(x, novaAposta(x, m, null, hoje, agora - 1000L * (9 - i)).copy(concurso = if (m == Modalidade.QUINA) 7196 else 3100, dataSorteio = hoje.plusDays(3), numeros = n))
                }
                // Um concurso com três apostas, uma delas premiada (as do exemplo são uma por concurso).
                val base = x.apostas.filter { it.modalidade == Modalidade.QUINA && it.apuracao?.confirmadaEm != null }.maxBy { it.dataSorteio!! }
                val ap = base.apuracao!!
                val fora = (1..80).filter { it !in ap.dezenasSorteadas }
                val repetido = (ap.dezenasSorteadas.take(3) + fora.take(2)).sorted()
                x.copy(apostas = x.apostas.map { o -> if (o.modalidade == Modalidade.QUINA && o.registrada && o.concurso < base.concurso - 5) o.copy(numeros = repetido) else o } +
                    base.copy(id = "extra-1", numero = base.numero + 20, numeros = (ap.dezenasSorteadas.take(3) + fora.take(2)).sorted(), apuracao = ap.copy(acertos = "3/5", premio = 12175, faixasPremiadas = listOf(3))) +
                    base.copy(id = "extra-2", numero = base.numero + 21, numeros = (ap.dezenasSorteadas.take(1) + fora.takeLast(4)).sorted(), apuracao = ap.copy(acertos = "1/5", premio = 0, faixasPremiadas = emptyList())))
            }
        }
        val estado = runBlocking { app.repo.atual() }
        regra.setContent { BolaoTema { AppRaiz() } }
        esperar()
        proximos(estado)
        fecharAvisos()
        app.destinoPendente.value = "notificacoes"
        esperar()
        fecharAvisos()
        // O Painel: os quatro botões, sem os jogos soltos.
        assertTrue(topo("Jogos em andamento") < topo("Rascunhos") && topo("Rascunhos") < topo("Jogos favoritos") && topo("Jogos favoritos") < topo("Jogos anteriores"))
        regra.onAllNodesWithText("Compartilhar").assertCountEquals(0)
        foto("480-painel-$s")
        // Jogos em andamento.
        regra.onNodeWithText("Jogos em andamento").performClick()
        esperar()
        fecharAvisos()
        foto("481-andamento-$s")
        regra.onAllNodes(SemanticsMatcher("abrir") { n -> n.config.getOrNull(SemanticsProperties.ContentDescription)?.any { it.startsWith("Abrir o concurso") } == true })[0].performClick()
        esperar()
        foto("482-andamento-aberto-$s")
        voltar()
        // Jogos anteriores: só os apurados, por data.
        regra.onNodeWithText("Jogos anteriores").performClick()
        esperar()
        fecharAvisos()
        val jogos = jogosAnteriores(estado)
        assertTrue(jogos.all { it.apuracao?.confirmadaEm != null })
        val concursos = concursosAnteriores(jogos)
        println("ANTERIORES ${jogos.size}: " + concursos.map { "${it.modalidade.nome} ${it.concurso} ${it.sorteio} x${it.apostas.size}" })
        regra.onNodeWithText("${jogos.size} jogos").assertIsDisplayed()
        regra.onNodeWithText("Agrupado por: Data do jogo").assertIsDisplayed()
        foto("483-data-$s")
        // Agrupar.
        fun agrupar(rotulo: String, nome: String) {
            regra.onNodeWithText("Agrupar").performClick()
            esperar()
            if (rotulo == "Modalidade") foto("484-menu-$s")
            regra.onNodeWithText(rotulo).performClick()
            esperar()
            regra.onNodeWithText("Agrupado por: $rotulo").assertIsDisplayed()
            foto(nome)
        }
        agrupar("Modalidade", "485-modalidade-$s")
        agrupar("Concurso", "486-concurso-$s")
        agrupar("Data do jogo", "487-data-$s")
        // Filtrar: a Quina e os premiados.
        regra.onNodeWithText("Filtrar").performClick()
        esperar()
        listOf("Todas", "Todo período").forEach { regra.onNodeWithText(it).assertIsSelected() }
        foto("488-filtro-$s")
        regra.onNodeWithText("Quina").performClick()
        esperar()
        regra.onNodeWithText("Quina").assertIsSelected()
        regra.onNodeWithText("Todo resultado").performScrollTo()
        esperar()
        foto("489-filtro-quina-$s")
        val daQuina = anterioresDoFiltro(jogos, FiltroDosAnteriores(modalidades = setOf(Modalidade.QUINA)))
        regra.onNodeWithText("Ver ${daQuina.size} jogo" + if (daQuina.size == 1) "" else "s").performClick()
        esperar()
        foto("490-filtrado-$s")
        // Segurar o concurso com três apostas marca as três; mais um concurso pela caixa.
        val c = concursos.first { it.apostas.size > 1 }
        val nome = "Quina ${c.concurso}"
        regra.onNodeWithText(nome).performTouchInput { longClick() }
        esperar()
        regra.onNodeWithText("${c.apostas.size} selecionadas").assertExists()
        foto("491-selecao-$s")
        println("ANTERIORES repeticoes " + concursosDeCadaJogo(estado).values.groupingBy { it }.eachCount())
        regra.onAllNodesWithText("Jogado em 3 concursos")[0].assertExists()
        regra.onNodeWithText("Jogar novamente").performClick()
        esperar()
        foto("492-confirmar-$s")
        val antes = runBlocking { app.repo.atual() }.apostas.count { it.registrada }
        regra.onNodeWithText("Apostar").performClick()
        esperar()
        foto("493-registradas-$s")
        val depois = runBlocking { app.repo.atual() }.apostas.filter { it.registrada }
        println("ANTERIORES registradas antes=$antes depois=${depois.size} " + depois.takeLast(3).map { "${it.modalidade} ${it.concurso} ${it.numeros}" })
        assertEquals(antes + c.apostas.size, depois.size)
        assertTrue(depois.sortedBy { it.criadaEm }.takeLast(c.apostas.size).all { it.concurso == estado.apostas.filter { a -> a.modalidade == Modalidade.QUINA }.maxOf { a -> a.concurso } + 1 })
        // Sair e entrar de novo: o filtro e o agrupamento voltam ao padrão.
        fecharAvisos()
        voltar()
        regra.onNodeWithText("Jogos anteriores").performClick()
        esperar()
        regra.onNodeWithText("Todas modalidades · Todo período · Todo resultado").assertExists()
        regra.onNodeWithText("Agrupado por: Data do jogo").assertExists()
    }

    @Test
    fun escuro() = percorrer("escuro")

    @Test
    @Config(qualifiers = "w380dp-h845dp-notnight-xhdpi")
    fun claro() = percorrer("claro")
}
