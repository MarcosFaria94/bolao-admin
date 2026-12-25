package io.github.marcosfaria94.bolao.ui.caixa

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Password
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.marcosfaria94.bolao.ui.comum.ALTURA_DA_ALCA
import io.github.marcosfaria94.bolao.ui.comum.AlcaLateral
import io.github.marcosfaria94.bolao.ui.comum.Animacoes
import io.github.marcosfaria94.bolao.ui.comum.FORMA_DA_ALCA
import io.github.marcosfaria94.bolao.ui.comum.Icones
import io.github.marcosfaria94.bolao.ui.comum.ItemDoMenuLateral
import io.github.marcosfaria94.bolao.ui.comum.PainelLateral
import io.github.marcosfaria94.bolao.ui.tema.AzulMarinho
import io.github.marcosfaria94.bolao.ui.tema.Dourado
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * O menu do app na página da Loteria (desde a 0.45, pela alça "<"). Desde a 0.46 (pedido do usuário) o "Efetivar apostas" é um
 * botão à parte, um apêndice logo abaixo da alça ([BotaoDeEfetivar]), e o preenchimento do CPF e da senha é automático: só
 * aparece no menu enquanto não está configurado (depois, muda-se e apaga-se em Ajustes).
 */

/** A pendência "Apostas não efetivadas" abre a Loteria com o botão "Efetivar apostas" em destaque (até a 0.45, o menu aberto). */
const val ROTA_EFETIVAR = "caixa?efetivar=destaque"

const val ABRIR_O_MENU = "Abrir o menu do app"
const val TITULO_DO_MENU = "Menu do app"
const val MENU_VOLTAR = "Voltar"
const val MENU_AVANCAR = "Avançar"
const val MENU_PREENCHIMENTO = "Preenchimento automático"
/** A linha dos Ajustes que muda ou apaga o preenchimento automático (o nome inteiro não cabe nela). */
const val LOGIN_DA_CAIXA = "Login da Caixa"
const val MENU_RECARREGAR = "Recarregar página"

/** As mensagens do "Efetivar apostas", quando a janela não abre (desde a 0.45). */
const val SEM_APOSTAS_PARA_EFETIVAR = "Nenhuma aposta para efetivar."
const val ENTRE_PARA_EFETIVAR = "Entre na sua conta no site da Caixa para efetivar as apostas."

/** O nome do botão "Efetivar apostas" para quem não vê a tela (e os testes): "Efetivar apostas: 3 para efetivar". */
fun nomeDoBotaoDeEfetivar(pendentes: Int): String = when (pendentes) {
    0 -> "$EFETIVAR_APOSTAS: nenhuma para efetivar"
    1 -> "$EFETIVAR_APOSTAS: 1 para efetivar"
    else -> "$EFETIVAR_APOSTAS: $pendentes para efetivar"
}

/** A cor da alça na página: o azul do cadeado, um pouco mais firme para aparecer no meio dela. */
private val COR_DA_ALCA = Color(COR_DO_CADEADO).copy(alpha = 0.6f)

/** O apêndice da alça (o "Efetivar apostas"): o tamanho e o vão entre os dois. */
val LARGURA_DO_EFETIVAR = 46.dp
val ALTURA_DO_EFETIVAR = 54.dp
private val VAO_DO_EFETIVAR = 8.dp

/** A alça "<" do menu, no meio da página, na borda direita. */
@Composable
fun BoxScope.AlcaDoMenu(navegador: NavegadorDaCaixa) {
    if (navegador.menuAberto) return
    AlcaLateral(ABRIR_O_MENU, fundo = COR_DA_ALCA, tinta = Color.White) {
        navegador.usou()
        navegador.abrirMenu()
    }
}

/**
 * O botão "Efetivar apostas" (desde a 0.46, pedido do usuário: "crie um botão para efetivar apostas e coloque ele próximo do
 * botão do Menu, tipo um apêndice superior ou inferior"): uma aba encostada na borda, logo abaixo da alça. Com apostas
 * esperando o site, azul-marinho com a prancheta dourada e o número num selo vermelho; sem nenhuma, discreto como a alça. Em
 * [NavegadorDaCaixa.efetivarEmDestaque] (aberto pela pendência), um contorno dourado que pulsa.
 */
@Composable
fun BoxScope.BotaoDeEfetivar(navegador: NavegadorDaCaixa, pendentes: Int) {
    if (navegador.menuAberto) return
    val chama = pendentes > 0
    val destaque = navegador.efetivarEmDestaque
    val abaixoDaAlca = ALTURA_DA_ALCA / 2 + VAO_DO_EFETIVAR + ALTURA_DO_EFETIVAR / 2
    Box(Modifier.align(Alignment.CenterEnd).offset(y = abaixoDaAlca)) {
        if (destaque && Animacoes.ligadas) AnelDoDestaque()
        Surface(
            onClick = { navegador.pedirEfetivacao(navegador.efetivacaoRapida) },
            shape = FORMA_DA_ALCA,
            color = if (chama) AzulMarinho else COR_DA_ALCA,
            contentColor = if (chama) Dourado else Color.White,
            border = if (destaque) BorderStroke(2.5.dp, Dourado) else null,
            modifier = Modifier
                .size(width = LARGURA_DO_EFETIVAR, height = ALTURA_DO_EFETIVAR)
                .semantics { contentDescription = nomeDoBotaoDeEfetivar(pendentes) },
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (navegador.verificandoParaEfetivar) {
                    CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = LocalContentColor.current)
                } else {
                    Icon(Icones.Prancheta, contentDescription = null, modifier = Modifier.size(28.dp))
                }
            }
        }
        if (chama) {
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .offset(x = (-8).dp, y = (-8).dp)
                    .heightIn(min = 20.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFE53935))
                    .border(1.5.dp, Color.White, RoundedCornerShape(10.dp))
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(if (pendentes > 99) "99+" else "$pendentes", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** O anel dourado que cresce e some em volta do botão em destaque. */
@Composable
private fun BoxScope.AnelDoDestaque() {
    val pulso = rememberInfiniteTransition(label = "efetivar")
    val escala by pulso.animateFloat(1f, 1.35f, infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart), label = "anel")
    val alfa by pulso.animateFloat(0.9f, 0f, infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart), label = "alfa")
    Box(Modifier.matchParentSize().scale(escala).border(2.5.dp, Dourado.copy(alpha = alfa), FORMA_DA_ALCA))
}

/** O menu aberto ([PainelLateral]). O "Preenchimento automático" só aparece enquanto não está configurado. */
@Composable
fun BoxScope.MenuDaLoteria(navegador: NavegadorDaCaixa) {
    val configurado = remember(navegador.menuAberto) { navegador.credenciais.configuradas() }
    PainelLateral(TITULO_DO_MENU, aoFechar = { navegador.fecharMenu() }) {
        ItemDoMenuLateral(Icons.AutoMirrored.Outlined.ArrowBack, MENU_VOLTAR, habilitado = navegador.podeVoltar) {
            navegador.fecharMenu(); navegador.usou(); navegador.voltar()
        }
        ItemDoMenuLateral(Icons.AutoMirrored.Outlined.ArrowForward, MENU_AVANCAR, habilitado = navegador.podeAvancar) {
            navegador.fecharMenu(); navegador.usou(); navegador.avancar()
        }
        ItemDoMenuLateral(Icons.Outlined.Refresh, MENU_RECARREGAR) {
            navegador.fecharMenu(); navegador.usou(); navegador.recarregar()
        }
        if (!configurado) {
            // A janela abre pela tela da Loteria ([JanelaDoPreenchimentoDaLoteria]), com o menu já fechado.
            ItemDoMenuLateral(Icons.Outlined.Password, MENU_PREENCHIMENTO) {
                navegador.fecharMenu()
                navegador.configurandoPreenchimento = true
            }
        }
    }
}

/** A janela do "Preenchimento automático" na tela da Loteria (pelo menu). Guardado, ele já vale para a página aberta. */
@Composable
fun JanelaDoPreenchimentoDaLoteria(navegador: NavegadorDaCaixa) {
    if (!navegador.configurandoPreenchimento) return
    JanelaDoPreenchimento(
        navegador.credenciais,
        aoAvisar = { navegador.aviso = it; navegador.cuidarDoLogin() },
        aoFechar = { navegador.configurandoPreenchimento = false },
    )
}

/** Os avisos do preenchimento automático. */
const val PREENCHIMENTO_GUARDADO = "Preenchimento automático ligado. Para mudar ou apagar: Ajustes > $LOGIN_DA_CAIXA."
const val PREENCHIMENTO_NAO_GUARDADO = "Não deu para guardar com segurança neste celular."
const val PREENCHIMENTO_APAGADO = "Preenchimento automático apagado."
const val PREENCHIMENTO_RECUSADO = "A Caixa não aceitou o CPF ou a senha guardados. Confira em Ajustes > $LOGIN_DA_CAIXA."
const val TEXTO_DO_PREENCHIMENTO =
    "O CPF e a senha ficam guardados só neste celular, criptografados. Quando a tela de entrar da Caixa abrir na Loteria, o app " +
        "preenche os campos sozinho; tocar em Próximo e em Entrar continua com você."

/** O endereço é uma página segura da própria Caixa: só nela o app procura a tela de entrar (o script confere de novo). */
fun ehPaginaDaCaixa(url: String?): Boolean {
    val u = url?.trim().orEmpty()
    if (!u.startsWith("https://", ignoreCase = true)) return false
    val host = runCatching { java.net.URI(u.substringBefore('#').substringBefore('?')).host }.getOrNull()?.lowercase() ?: return false
    return host == "caixa.gov.br" || host.endsWith(".caixa.gov.br")
}

/** Só os números do CPF digitado (até 11). */
fun numerosDoCpf(texto: String): String = texto.filter { it.isDigit() }.take(11)

/**
 * A janela do "Preenchimento automático" (na Loteria e nos Ajustes): o CPF e a senha da conta da Caixa (com o olho para ver a senha). Feita sobre um Dialog
 * que ocupa a tela, como a do preço do volante: com um campo de texto, o AlertDialog não deixa os testes de tela terminarem.
 * Tocar fora dela fecha sem salvar.
 */
@Composable
fun JanelaDoPreenchimento(credenciais: CredenciaisDaCaixa, aoAvisar: (String) -> Unit, aoFechar: () -> Unit) {
    val configurado = remember { credenciais.configuradas() }
    var cpf by remember { mutableStateOf(credenciais.cpf().orEmpty()) }
    var senha by remember { mutableStateOf("") }
    var vendo by remember { mutableStateOf(false) }
    val pronto = cpf.length == 11 && (senha.isNotEmpty() || configurado)
    Dialog(onDismissRequest = aoFechar, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Box(
            Modifier
                .fillMaxSize()
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = aoFechar)
                .imePadding()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 6.dp,
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    // O toque dentro da janela não fecha.
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
            ) {
                Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(MENU_PREENCHIMENTO, style = MaterialTheme.typography.headlineSmall)
                    Text(TEXTO_DO_PREENCHIMENTO, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(
                        value = cpf,
                        onValueChange = { cpf = numerosDoCpf(it) },
                        label = { Text("CPF") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = senha,
                        onValueChange = { senha = it },
                        label = { Text(if (configurado) "Senha (vazia = a mesma)" else "Senha") },
                        singleLine = true,
                        visualTransformation = if (vendo) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(onClick = { vendo = !vendo }) {
                                Icon(if (vendo) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, if (vendo) "Esconder a senha" else "Mostrar a senha")
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        if (configurado) TextButton(onClick = { credenciais.apagar(); aoFechar(); aoAvisar(PREENCHIMENTO_APAGADO) }) { Text("Apagar", color = MaterialTheme.colorScheme.error) }
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = aoFechar) { Text("Cancelar") }
                        TextButton(enabled = pronto, onClick = {
                            val guardou = credenciais.salvar(cpf, senha.ifEmpty { credenciais.senha().orEmpty() })
                            aoFechar()
                            aoAvisar(if (guardou) PREENCHIMENTO_GUARDADO else PREENCHIMENTO_NAO_GUARDADO)
                        }) { Text("Salvar") }
                    }
                }
            }
        }
    }
}

/**
 * O CPF e a senha do "Preenchimento automático" (desde a 0.45): só neste celular, fora dos dados do bolão (que vão para o backup
 * e para o grupo), criptografados com uma chave do Android Keystore (que não sai do celular: num celular novo ou num backup
 * restaurado eles não abrem, e é preciso configurar de novo).
 */
class CredenciaisDaCaixa(context: Context) {
    private val prefs = context.getSharedPreferences("caixa_preenchimento", Context.MODE_PRIVATE)

    fun cpf(): String? = ler(CPF)
    fun senha(): String? = ler(SENHA)

    /** Os dois estão guardados e abrem neste celular. */
    fun configuradas(): Boolean = !cpf().isNullOrEmpty() && !senha().isNullOrEmpty()

    /** Guarda os dois; false = o Keystore não funcionou (nada fica guardado). */
    fun salvar(cpf: String, senha: String): Boolean = runCatching {
        prefs.edit().putString(CPF, cifrar(cpf)).putString(SENHA, cifrar(senha)).apply()
    }.isSuccess

    fun apagar() {
        prefs.edit().clear().apply()
    }

    private fun chave(): SecretKey {
        val ks = KeyStore.getInstance(LOJA).apply { load(null) }
        (ks.getEntry(APELIDO, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val g = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, LOJA)
        g.init(
            KeyGenParameterSpec.Builder(APELIDO, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build(),
        )
        return g.generateKey()
    }

    private fun cifrar(texto: String): String {
        val c = Cipher.getInstance(CIFRA)
        c.init(Cipher.ENCRYPT_MODE, chave())
        return Base64.encodeToString(c.iv + c.doFinal(texto.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
    }

    private fun ler(k: String): String? = runCatching {
        val b = Base64.decode(prefs.getString(k, null) ?: return null, Base64.NO_WRAP)
        val c = Cipher.getInstance(CIFRA)
        c.init(Cipher.DECRYPT_MODE, chave(), GCMParameterSpec(128, b, 0, 12))
        String(c.doFinal(b, 12, b.size - 12), Charsets.UTF_8)
    }.getOrNull()

    private companion object {
        const val LOJA = "AndroidKeyStore"
        const val APELIDO = "bolao_preenchimento_caixa"
        const val CIFRA = "AES/GCM/NoPadding"
        const val CPF = "cpf"
        const val SENHA = "senha"
    }
}
