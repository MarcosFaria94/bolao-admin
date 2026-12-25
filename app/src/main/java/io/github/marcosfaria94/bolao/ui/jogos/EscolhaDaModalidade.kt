package io.github.marcosfaria94.bolao.ui.jogos

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.marcosfaria94.bolao.domain.ConcursoEspecial
import io.github.marcosfaria94.bolao.domain.Especiais
import io.github.marcosfaria94.bolao.domain.Modalidade
import io.github.marcosfaria94.bolao.domain.Tarjas
import io.github.marcosfaria94.bolao.ui.comum.PuxarParaVoltar
import io.github.marcosfaria94.bolao.ui.comum.TarjaModalidade
import io.github.marcosfaria94.bolao.ui.tema.Dourado
import java.time.Instant

/** Uma opção da lista das modalidades: a modalidade ou um concurso especial dela. */
data class OpcaoDeModalidade(val modalidade: Modalidade, val especial: ConcursoEspecial? = null)

/** A altura das tarjas da lista. */
private val TAMANHO_DA_TARJA = 52.dp

/**
 * A pergunta "Em que modalidade?" e a lista com as tarjas, como na tela Jogos (a etapa 1 da calculadora e, desde a 0.46, o começo
 * das Estatísticas); a [escolhida] com o contorno dourado. [nomeDe]: o nome de cada uma para quem não vê a tela (e os testes).
 */
@Composable
fun ListaDeModalidades(
    lista: List<OpcaoDeModalidade>,
    escolhida: OpcaoDeModalidade? = null,
    nomeDe: (OpcaoDeModalidade) -> String,
    aoEscolher: (OpcaoDeModalidade) -> Unit,
) {
    ColunaDaEtapa {
        Pergunta(PERGUNTA_DA_MODALIDADE)
        lista.forEach { x ->
            val esta = x == escolhida
            TarjaModalidade(
                x.modalidade,
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .then(if (esta) Modifier.border(3.dp, Dourado, RoundedCornerShape(TAMANHO_DA_TARJA * Tarjas.CANTO + 3.dp)).padding(3.dp) else Modifier)
                    .clip(RoundedCornerShape(TAMANHO_DA_TARJA * Tarjas.CANTO))
                    .clickable(role = Role.RadioButton) { aoEscolher(x) }
                    .semantics { contentDescription = nomeDe(x); selected = esta },
                altura = TAMANHO_DA_TARJA,
                especial = x.especial,
            )
        }
    }
}

/**
 * As opções das Estatísticas: todas as modalidades que as têm e, no fim, os concursos especiais com apostas abertas (a Mega da
 * Virada tem as Estatísticas só dela, das outras Mega da Virada; até a 0.45 abriam pelos Detalhes do especial).
 */
fun opcoesDasEstatisticas(agora: Instant, especiais: List<ConcursoEspecial> = Especiais.CONHECIDOS): List<OpcaoDeModalidade> =
    Modalidade.ATIVAS.filter { temEstatisticas(it) }.map { OpcaoDeModalidade(it) } +
        especiais.filter { it.momento().isAfter(agora) && temEstatisticas(it.modalidade) }.sortedBy { it.sorteio }.map { OpcaoDeModalidade(it.modalidade, it) }

/** "Estatísticas da Quina", "Estatísticas da Mega da Virada". */
fun nomeDaModalidadeNasEstatisticas(o: OpcaoDeModalidade): String = "Estatísticas da ${o.especial?.nome ?: o.modalidade.nome}"

/** O nome do fundo escurecido (tocar fecha). */
const val FORA_DAS_ESTATISTICAS = "Fechar a escolha das estatísticas"

/**
 * O começo das Estatísticas pelo menu dos Jogos (desde a 0.46, pedido do usuário: "passe uma tela de seleção de modalidade igual a
 * da calculadora"): o mesmo pop-up da calculadora ([CalculadoraPopup]), só com a escolha da modalidade. Tocar fora, puxar para
 * baixo ou o voltar do celular fecham.
 */
@Composable
fun EscolhaDasEstatisticas(aoEscolher: (OpcaoDeModalidade) -> Unit, aoFechar: () -> Unit) {
    val fechar by rememberUpdatedState(aoFechar)
    val opcoes = remember { opcoesDasEstatisticas(Instant.now()) }
    BackHandler { fechar() }
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.5f))
                .pointerInput(Unit) { detectTapGestures { fechar() } }
                .semantics { contentDescription = FORA_DAS_ESTATISTICAS },
        )
        PuxarParaVoltar(aoVoltar = { fechar() }, modifier = Modifier.align(Alignment.BottomCenter).fillMaxHeight(FRACAO_DA_ALTURA)) {
            Surface(
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                shadowElevation = 12.dp,
                modifier = Modifier.fillMaxSize(),
            ) {
                Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.navigationBars)) {
                    // O alto não rola, mas passa o arrasto para baixo ao puxão que fecha.
                    Column(Modifier.fillMaxWidth().scrollable(rememberScrollableState { 0f }, Orientation.Vertical)) {
                        Box(
                            Modifier
                                .padding(top = 10.dp)
                                .align(Alignment.CenterHorizontally)
                                .size(width = 40.dp, height = 5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(MaterialTheme.colorScheme.outlineVariant),
                        )
                        Text(
                            TITULO_ESTATISTICAS,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 8.dp),
                        )
                    }
                    Box(Modifier.weight(1f)) { ListaDeModalidades(opcoes, nomeDe = ::nomeDaModalidadeNasEstatisticas, aoEscolher = aoEscolher) }
                }
            }
        }
    }
}
