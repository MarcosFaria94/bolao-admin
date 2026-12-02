package io.github.marcosfaria94.bolao.ui.caixa

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Password
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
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
import io.github.marcosfaria94.bolao.ui.comum.Icones
import io.github.marcosfaria94.bolao.ui.tema.Dourado
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * O menu do app na página da Loteria (desde a 0.45). Pedido do usuário: "extinga o botão de Efetivar aposta. Ao mesmo tempo,
 * crie um botão < no meio da página da tela que abre um menu próprio... Um dos itens desse Menu é realmente Efetivar apostas,
 * outro é Voltar, Avançar, outro é Preenchimento rápido... Ponha também Recarregar página nesse Menu. Esse Menu ele abre só
 * numa parte da tela, e ao clicar fora ou para recolher ele fecha instantaneamente."
 */

/** A pendência "Apostas não efetivadas" abre a Loteria com o menu aberto e o "Efetivar apostas" em destaque. */
const val ROTA_MENU_EFETIVAR = "caixa?menu=efetivar"

/** O item em destaque pelo endereço ([ROTA_MENU_EFETIVAR]). */
const val ITEM_EFETIVAR = "efetivar"

const val ABRIR_O_MENU = "Abrir o menu do app"
const val RECOLHER_O_MENU = "Recolher o menu"
const val TITULO_DO_MENU = "Menu do app"
const val MENU_VOLTAR = "Voltar"
const val MENU_AVANCAR = "Avançar"
const val MENU_PREENCHIMENTO = "Preenchimento rápido"
const val CONFIGURAR_PREENCHIMENTO = "Configurar o preenchimento rápido"
const val MENU_RECARREGAR = "Recarregar página"

/** As mensagens do "Efetivar apostas" do menu, quando a área não abre (desde a 0.45). */
const val SEM_APOSTAS_PARA_EFETIVAR = "Nenhuma aposta para efetivar."
const val ENTRE_PARA_EFETIVAR = "Entre na sua conta no site da Caixa para efetivar as apostas."

/** O nome do item "Efetivar apostas" para quem não vê a tela (e os testes): "Efetivar apostas: 3 para efetivar". */
fun nomeDoItemDeEfetivar(pendentes: Int): String = when (pendentes) {
    0 -> "$EFETIVAR_APOSTAS: nenhuma para efetivar"
    1 -> "$EFETIVAR_APOSTAS: 1 para efetivar"
    else -> "$EFETIVAR_APOSTAS: $pendentes para efetivar"
}

/**
 * A mensagem depois do "Preenchimento rápido": o script devolve os campos que preencheu ("cpf,senha", "cpf", "senha" ou
 * vazio; null = a página não respondeu).
 */
fun mensagemDoPreenchimento(resposta: String?): String {
    val campos = resposta.orEmpty().split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    return when {
        "cpf" in campos && "senha" in campos -> "CPF e senha preenchidos. Toque em entrar no site."
        "cpf" in campos -> "CPF preenchido. Na tela da senha, toque de novo em Preenchimento rápido."
        "senha" in campos -> "Senha preenchida. Toque em entrar no site."
        resposta == null -> "A página não respondeu. Espere ela abrir e tente de novo."
        else -> "Não achei os campos de CPF e senha nesta página. Abra a tela de entrar do site da Caixa."
    }
}

/** A cor da alça e do selo: a do ícone dos cookies (como o cadeado), mais firme para aparecer no meio da página. */
private fun corDaAlca(c: PosicaoDoCookie?): Color = corDoCadeado(c).let { it.copy(alpha = it.alpha.coerceAtLeast(0.6f)) }

/**
 * A alça "<" do menu, no meio da página, na borda direita. Com apostas esperando o site, o número num selo vermelho (como o
 * botão de efetivar da 0.42 a 0.44).
 */
@Composable
fun BoxScope.AlcaDoMenu(navegador: NavegadorDaCaixa, pendentes: Int) {
    if (navegador.menuAberto) return
    val fundo = corDaAlca(navegador.cookie)
    Box(Modifier.align(Alignment.CenterEnd)) {
        Surface(
            onClick = { navegador.usou(); navegador.abrirMenu() },
            shape = RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp),
            color = fundo,
            contentColor = corDoIconeDoCadeado(fundo),
            modifier = Modifier.size(width = 28.dp, height = 64.dp).semantics { contentDescription = ABRIR_O_MENU },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = null, modifier = Modifier.size(26.dp))
            }
        }
        if (pendentes > 0) {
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

/**
 * O menu aberto: um painel na direita da página (só uma parte da tela), com os itens. Tocar fora dele ou no "recolher" fecha
 * na hora. O item [NavegadorDaCaixa.destaque] fica dourado.
 */
@Composable
fun BoxScope.MenuDaLoteria(navegador: NavegadorDaCaixa) {
    val credenciais = navegador.credenciais
    // A janela da configuração abre pela tela da Loteria ([JanelaDoPreenchimentoDaLoteria]), com o menu já fechado.
    fun configurar() {
        navegador.fecharMenu()
        navegador.configurandoPreenchimento = true
    }
    // Fora do painel: o primeiro toque já fecha (e não vai para o site).
    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false).consume()
                    navegador.fecharMenu()
                }
            },
    )
    Surface(
        shape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 10.dp,
        tonalElevation = 2.dp,
        modifier = Modifier.align(Alignment.CenterEnd).width(292.dp),
    ) {
        Column(Modifier.padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 8.dp)) {
                Text(TITULO_DO_MENU, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                IconButton(onClick = { navegador.fecharMenu() }) {
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = RECOLHER_O_MENU)
                }
            }
            HorizontalDivider(Modifier.padding(end = 6.dp, bottom = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
            ItemDoMenu(
                Icones.Prancheta, EFETIVAR_APOSTAS,
                descricao = nomeDoItemDeEfetivar(navegador.pendentes),
                destaque = navegador.destaque == ITEM_EFETIVAR,
                aoTocar = { navegador.pedirEfetivacao(navegador.efetivacaoRapida) },
            ) {
                if (navegador.verificandoParaEfetivar) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                } else if (navegador.pendentes > 0) {
                    Box(
                        Modifier.heightIn(min = 22.dp).clip(RoundedCornerShape(11.dp)).background(Color(0xFFE53935)).padding(horizontal = 7.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("${navegador.pendentes}", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            ItemDoMenu(Icons.AutoMirrored.Outlined.ArrowBack, MENU_VOLTAR, habilitado = navegador.podeVoltar, aoTocar = {
                navegador.fecharMenu(); navegador.usou(); navegador.voltar()
            })
            ItemDoMenu(Icons.AutoMirrored.Outlined.ArrowForward, MENU_AVANCAR, habilitado = navegador.podeAvancar, aoTocar = {
                navegador.fecharMenu(); navegador.usou(); navegador.avancar()
            })
            ItemDoMenu(Icons.Outlined.Password, MENU_PREENCHIMENTO, aoTocar = {
                val cpf = credenciais.cpf()
                val senha = credenciais.senha()
                if (cpf == null || senha == null) {
                    configurar()
                } else {
                    navegador.fecharMenu()
                    navegador.preencher(cpf, senha)
                }
            }) {
                IconButton(onClick = { configurar() }, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Outlined.Settings, contentDescription = CONFIGURAR_PREENCHIMENTO, modifier = Modifier.size(20.dp))
                }
            }
            ItemDoMenu(Icons.Outlined.Refresh, MENU_RECARREGAR, aoTocar = {
                navegador.fecharMenu(); navegador.usou(); navegador.recarregar()
            })
        }
    }
}

/** A janela do "Preenchimento rápido" (pela engrenagem do menu, ou na primeira vez que ele é tocado), na tela da Loteria. */
@Composable
fun JanelaDoPreenchimentoDaLoteria(navegador: NavegadorDaCaixa) {
    if (!navegador.configurandoPreenchimento) return
    val credenciais = navegador.credenciais
    JanelaDoPreenchimento(
        credenciais,
        aoSalvar = { cpf, senha ->
            navegador.configurandoPreenchimento = false
            navegador.aviso = if (credenciais.salvar(cpf, senha)) PREENCHIMENTO_GUARDADO else PREENCHIMENTO_NAO_GUARDADO
        },
        aoApagar = {
            navegador.configurandoPreenchimento = false
            credenciais.apagar()
            navegador.aviso = PREENCHIMENTO_APAGADO
        },
        aoFechar = { navegador.configurandoPreenchimento = false },
    )
}

/** Uma linha do menu: o ícone, o [texto] e, no fim, o que vier em [fim] (o número, a engrenagem). */
@Composable
private fun ItemDoMenu(
    icone: ImageVector,
    texto: String,
    descricao: String? = null,
    habilitado: Boolean = true,
    destaque: Boolean = false,
    aoTocar: () -> Unit,
    fim: (@Composable () -> Unit)? = null,
) {
    val forma = RoundedCornerShape(12.dp)
    val cor = if (habilitado) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(end = 6.dp)
            .clip(forma)
            .then(if (destaque) Modifier.background(Dourado.copy(alpha = 0.22f)).border(2.dp, Dourado, forma) else Modifier)
            .clickable(enabled = habilitado, onClick = aoTocar)
            .heightIn(min = 50.dp)
            .padding(start = 10.dp, end = 6.dp)
            .semantics(mergeDescendants = fim == null) { if (descricao != null) contentDescription = descricao },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icone, contentDescription = null, tint = cor, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Text(
            texto,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (destaque) FontWeight.Bold else FontWeight.Medium,
            color = cor,
            modifier = Modifier.weight(1f),
        )
        fim?.invoke()
    }
}

/** Os avisos da configuração do preenchimento rápido. */
const val PREENCHIMENTO_GUARDADO = "Preenchimento rápido guardado neste celular."
const val PREENCHIMENTO_NAO_GUARDADO = "Não deu para guardar com segurança neste celular."
const val PREENCHIMENTO_APAGADO = "Preenchimento rápido apagado."
const val TEXTO_DO_PREENCHIMENTO =
    "O CPF e a senha ficam guardados só neste celular, criptografados. O app preenche os campos da tela de entrar do site " +
        "da Caixa; tocar em entrar continua com você."

/** Só os números do CPF digitado (até 11). */
fun numerosDoCpf(texto: String): String = texto.filter { it.isDigit() }.take(11)

/**
 * A janela do "Preenchimento rápido": o CPF e a senha da conta da Caixa (com o olho para ver a senha). Feita sobre um Dialog
 * que ocupa a tela, como a do preço do volante: com um campo de texto, o AlertDialog não deixa os testes de tela terminarem.
 * Tocar fora dela fecha sem salvar.
 */
@Composable
private fun JanelaDoPreenchimento(
    credenciais: CredenciaisDaCaixa,
    aoSalvar: (String, String) -> Unit,
    aoApagar: () -> Unit,
    aoFechar: () -> Unit,
) {
    val configurado = remember { credenciais.cpf() != null }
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
                        if (configurado) TextButton(onClick = aoApagar) { Text("Apagar", color = MaterialTheme.colorScheme.error) }
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = aoFechar) { Text("Cancelar") }
                        TextButton(enabled = pronto, onClick = { aoSalvar(cpf, senha.ifEmpty { credenciais.senha().orEmpty() }) }) { Text("Salvar") }
                    }
                }
            }
        }
    }
}

/**
 * O CPF e a senha do "Preenchimento rápido" (desde a 0.45): só neste celular, fora dos dados do bolão (que vão para o backup
 * e para o grupo), criptografados com uma chave do Android Keystore (que não sai do celular: num celular novo ou num backup
 * restaurado eles não abrem, e é preciso configurar de novo).
 */
class CredenciaisDaCaixa(context: Context) {
    private val prefs = context.getSharedPreferences("caixa_preenchimento", Context.MODE_PRIVATE)

    fun cpf(): String? = ler(CPF)
    fun senha(): String? = ler(SENHA)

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
