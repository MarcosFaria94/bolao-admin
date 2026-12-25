package io.github.marcosfaria94.bolao.ui.comum

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/*
 * O menu lateral (desde a 0.45 na Loteria; desde a 0.46 também nos Jogos, pedido do usuário: "crie um menu lateral de menu na
 * direita"): a alça "<" no meio da borda direita da tela e o painel com os itens, que ocupa só uma parte da tela. Tocar fora
 * dele ou no recolher ">" fecha na hora.
 */

const val RECOLHER_O_MENU = "Recolher o menu"

/** O tamanho da alça. */
val LARGURA_DA_ALCA = 28.dp
val ALTURA_DA_ALCA = 64.dp

/** O canto da alça (e do que fica encostado nela): redondo só do lado de dentro da tela. */
val FORMA_DA_ALCA = RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp)

/** A alça "<", no meio da borda direita. [descricao]: o nome dela para quem não vê a tela (e os testes). */
@Composable
fun BoxScope.AlcaLateral(descricao: String, fundo: Color, tinta: Color, aoTocar: () -> Unit) {
    Surface(
        onClick = aoTocar,
        shape = FORMA_DA_ALCA,
        color = fundo,
        contentColor = tinta,
        modifier = Modifier
            .align(Alignment.CenterEnd)
            .size(width = LARGURA_DA_ALCA, height = ALTURA_DA_ALCA)
            .semantics { contentDescription = descricao },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = null, modifier = Modifier.size(26.dp))
        }
    }
}

/** O painel aberto, na direita: o [titulo], o recolher ">" e os [itens]. O primeiro toque fora dele fecha (e não vai para a tela). */
@Composable
fun BoxScope.PainelLateral(titulo: String, aoFechar: () -> Unit, itens: @Composable ColumnScope.() -> Unit) {
    val fechar by rememberUpdatedState(aoFechar)
    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false).consume()
                    fechar()
                }
            },
    )
    Surface(
        shape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 10.dp,
        modifier = Modifier.align(Alignment.CenterEnd).width(292.dp),
    ) {
        Column(Modifier.padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 8.dp)) {
                Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                IconButton(onClick = aoFechar) {
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = RECOLHER_O_MENU)
                }
            }
            HorizontalDivider(Modifier.padding(end = 6.dp, bottom = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
            itens()
        }
    }
}

/** Uma linha do menu lateral: o ícone e o [texto]. */
@Composable
fun ItemDoMenuLateral(
    icone: ImageVector,
    texto: String,
    habilitado: Boolean = true,
    aoTocar: () -> Unit,
) {
    val cor = if (habilitado) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(end = 6.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = habilitado, onClick = aoTocar)
            .heightIn(min = 50.dp)
            .padding(start = 10.dp, end = 6.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icone, contentDescription = null, tint = cor, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Text(texto, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = cor, modifier = Modifier.weight(1f))
    }
}
