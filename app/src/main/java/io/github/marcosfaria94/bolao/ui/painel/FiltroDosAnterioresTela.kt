package io.github.marcosfaria94.bolao.ui.painel

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AllInclusive
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.marcosfaria94.bolao.data.Estado
import io.github.marcosfaria94.bolao.domain.Datas
import io.github.marcosfaria94.bolao.domain.Modalidade
import io.github.marcosfaria94.bolao.ui.comum.EmblemaIcone
import io.github.marcosfaria94.bolao.ui.comum.SeloModalidade
import io.github.marcosfaria94.bolao.ui.comum.corCirculo
import io.github.marcosfaria94.bolao.ui.comum.deslizarParaFechar
import io.github.marcosfaria94.bolao.ui.home.Grade
import io.github.marcosfaria94.bolao.ui.home.MESES
import io.github.marcosfaria94.bolao.ui.home.Quadrinho
import io.github.marcosfaria94.bolao.ui.home.TituloDoFiltro

/** O endereço do "Filtrar" dos jogos anteriores (desde a 0.48). */
const val ROTA_FILTRO_ANTERIORES = "jogos-anteriores/filtro"

/**
 * "Filtrar" os jogos anteriores (desde a 0.48, pedido do usuário: "como no Histórico"): os mesmos quadrinhos do filtro da Home,
 * com as modalidades e os meses (vários de cada vez; só os que têm jogo apurado) e o resultado (um só). Cada toque já vale;
 * "Limpar filtro" volta a tudo e "Ver N jogos" (ou deslizar o dedo para o lado, ou puxar para baixo) volta à lista.
 */
@Composable
fun FiltroDosAnterioresTela(estado: Estado, filtro: FiltroDosAnteriores, mudar: (FiltroDosAnteriores) -> Unit, aoFechar: () -> Unit) {
    val jogos = jogosAnteriores(estado)
    val modalidades = jogos.map { it.modalidade }.distinct().sortedBy { it.ordinal }
    val meses = jogos.map(::mesDoJogo).distinct().sortedDescending()
    val quantos = anterioresDoFiltro(jogos, filtro).size

    Column(Modifier.fillMaxSize().deslizarParaFechar(aoFechar)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp)) {
            TituloDoFiltro("MODALIDADE", primeiro = true)
            Grade(listOf<Modalidade?>(null) + modalidades, colunas = 3) { m ->
                val marcado = if (m == null) filtro.modalidades.isEmpty() else m in filtro.modalidades
                Quadrinho(
                    marcado = marcado,
                    altura = 92.dp,
                    aoTocar = { mudar(if (m == null) filtro.copy(modalidades = emptySet()) else filtro.comModalidade(m, modalidades)) },
                ) {
                    if (m == null) {
                        EmblemaIcone(Icons.Outlined.AllInclusive, corCirculo(), 38.dp, corIcone = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        SeloModalidade(m, tamanho = 38.dp)
                    }
                    Spacer(Modifier.height(6.dp))
                    RotuloDoQuadrinho(m?.nome ?: "Todas", marcado, 14)
                }
            }

            TituloDoFiltro("PERÍODO")
            QuadrinhoDeTexto(TODO_PERIODO, filtro.meses.isEmpty()) { mudar(filtro.copy(meses = emptySet())) }
            meses.groupBy { it.year }.forEach { (ano, doAno) ->
                Text(
                    ano.toString(),
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, top = 14.dp, bottom = 8.dp),
                )
                Grade(doAno, colunas = 3) { m ->
                    QuadrinhoDeTexto(MESES[m.monthValue - 1], m in filtro.meses, descricao = Datas.mesAnoCurto(m)) { mudar(filtro.comMes(m)) }
                }
            }

            TituloDoFiltro("RESULTADO")
            fun escolher(r: ResultadoDoJogo) = mudar(filtro.copy(resultado = r))
            QuadrinhoDeTexto(ResultadoDoJogo.TODOS.rotulo, filtro.resultado == ResultadoDoJogo.TODOS) { escolher(ResultadoDoJogo.TODOS) }
            Spacer(Modifier.height(10.dp))
            Grade(ResultadoDoJogo.entries - ResultadoDoJogo.TODOS, colunas = 2) { r ->
                QuadrinhoDeTexto(r.rotulo, filtro.resultado == r) { escolher(r) }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                "Toque para marcar quantas modalidades e meses quiser. O filtro volta ao padrão ao sair dos Jogos anteriores.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = { mudar(FiltroDosAnteriores()) }, enabled = !filtro.ehPadrao, modifier = Modifier.weight(1f).height(52.dp)) {
                Text("Limpar filtro", style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp))
            }
            Button(onClick = aoFechar, modifier = Modifier.weight(1f).height(52.dp)) {
                Text("Ver " + contadorDeJogos(quantos), style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/** Um quadrinho só com o texto (o período e o resultado). */
@Composable
private fun QuadrinhoDeTexto(texto: String, marcado: Boolean, altura: Dp = 52.dp, descricao: String? = null, aoTocar: () -> Unit) {
    Quadrinho(marcado = marcado, altura = altura, descricao = descricao, aoTocar = aoTocar) { RotuloDoQuadrinho(texto, marcado, 16) }
}

@Composable
private fun RotuloDoQuadrinho(texto: String, marcado: Boolean, letra: Int) {
    Text(
        texto,
        style = MaterialTheme.typography.bodyLarge.copy(fontSize = letra.sp, lineHeight = (letra + 4).sp),
        fontWeight = if (marcado) FontWeight.Bold else FontWeight.SemiBold,
        maxLines = 1,
    )
}
