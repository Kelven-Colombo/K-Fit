package com.kelven.kfit.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kelven.kfit.dominio.num
import kotlin.math.round
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val MAXIMO = 999.0

/**
 * Número grande com − e +. Segurar o botão repete; tocar no número abre o teclado.
 * `decimal` = carga: aceita vírgula e pode ficar vazia (sem carga).
 */
@Composable
fun Passo(rotulo: String, valor: Double?, passo: Double, decimal: Boolean, min: Double = 0.0, max: Double = MAXIMO, aoMudar: (Double?) -> Unit) {
    val valorAgora by rememberUpdatedState(valor)
    val mudarAgora by rememberUpdatedState(aoMudar)
    val foco = LocalFocusManager.current
    val medidor = rememberTextMeasurer()
    val pedirFoco = remember { FocusRequester() }
    var focado by remember { mutableStateOf(false) }
    var texto by remember { mutableStateOf(TextFieldValue()) }

    fun andar(sinal: Int) {
        val v = valorAgora
        val novo = (round(((v ?: 0.0) + sinal * passo) * 100) / 100).coerceIn(min, max)
        if (novo != v) mudarAgora(novo)
    }
    fun digitar(t: String) {
        val n = t.replace(',', '.').toDoubleOrNull()
        if (t.isBlank()) { if (decimal) mudarAgora(null) }
        else if (n != null && n in min..max) mudarAgora(if (decimal) round(n * 100) / 100 else round(n))
    }
    // Ao abrir o teclado, seleciona tudo: digitar já troca o número.
    LaunchedEffect(focado) {
        if (focado) {
            delay(60)
            texto = texto.copy(selection = TextRange(0, texto.text.length))
        }
    }

    Row(
        Modifier.fillMaxWidth().clip(Canto.botao).background(cores.poco)
            .border(if (focado) 2.dp else 1.dp, if (focado) cores.foco else cores.bordaCartao, Canto.botao).padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BotaoPasso(Icone.Menos, "Diminuir $rotulo") { foco.clearFocus(); andar(-1) }
        Row(
            Modifier.weight(1f).pointerInput(Unit) { detectTapGestures { pedirFoco.requestFocus() } },
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        ) {
            val mostrado = if (focado) texto else TextFieldValue(valor?.let(::num).orEmpty())
            val letra = Letra.numero.copy(fontSize = 28.sp, fontWeight = FontWeight.Bold, color = cores.texto, textAlign = TextAlign.Center)
            // O campo tem a largura do número, para a unidade ficar encostada nele.
            val largura = with(LocalDensity.current) { medidor.measure(mostrado.text.ifEmpty { "–" }, letra, maxLines = 1).size.width.toDp() } + 6.dp
            BasicTextField(
                value = mostrado,
                onValueChange = { novo ->
                    if (novo.text != mostrado.text) digitar(novo.text)
                    texto = novo
                },
                modifier = Modifier.alignByBaseline().width(largura.coerceAtMost(130.dp)).focusRequester(pedirFoco)
                    .onFocusChanged {
                        if (it.isFocused && !focado) texto = TextFieldValue(valorAgora?.let(::num).orEmpty())
                        focado = it.isFocused
                    }
                    .semantics { contentDescription = rotulo },
                textStyle = letra,
                singleLine = true,
                cursorBrush = SolidColor(cores.foco),
                keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { foco.clearFocus() }),
                decorationBox = { campo ->
                    Box(contentAlignment = Alignment.Center) {
                        if (mostrado.text.isEmpty()) Text("–", style = Letra.numero, fontSize = 28.sp, color = cores.texto3)
                        campo()
                    }
                },
            )
            Text(rotulo, Modifier.alignByBaseline(), fontSize = 13.sp, color = cores.texto3)
        }
        BotaoPasso(Icone.Mais, "Aumentar $rotulo") { foco.clearFocus(); andar(1) }
    }
}

private val CantoPasso = RoundedCornerShape(11.dp)

@Composable
private fun BotaoPasso(icone: Icone, nome: String, aoAndar: () -> Unit) {
    val andar by rememberUpdatedState(aoAndar)
    val escopo = rememberCoroutineScope()
    var apertado by remember { mutableStateOf(false) }
    Box(
        Modifier.scale(if (apertado) 0.93f else 1f).size(64.dp, 50.dp).clip(CantoPasso)
            .background(if (apertado) area.cor1 else cores.cartaoInterno).border(1.dp, cores.bordaCartao, CantoPasso)
            .semantics { contentDescription = nome; role = Role.Button; onClick { andar(); true } }
            .pointerInput(Unit) {
                detectTapGestures(onPress = {
                    apertado = true
                    var repetiu = false
                    val repetir = escopo.launch {
                        delay(450)
                        repetiu = true
                        while (true) {
                            andar()
                            delay(110)
                        }
                    }
                    val soltou = tryAwaitRelease()
                    repetir.cancel()
                    apertado = false
                    if (soltou && !repetiu) andar()
                })
            },
        contentAlignment = Alignment.Center,
    ) { Desenho(icone, tamanho = 24.dp, cor = if (apertado) Color.White else cores.texto) }
}
