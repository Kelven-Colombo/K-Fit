package com.kelven.kfit.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp

/** Campo de texto. `exemplo` aparece vazio; `linhas` > 1 cresce e aceita Enter. */
@Composable
fun CampoTexto(
    valor: String, rotulo: String, modifier: Modifier = Modifier, exemplo: String = "", linhas: Int = 1, maxLinhas: Int = Int.MAX_VALUE,
    icone: Icone? = null, mostrarRotulo: Boolean = true, busca: Boolean = false, aoMudar: (String) -> Unit,
) {
    val foco = LocalFocusManager.current
    var focado by remember { mutableStateOf(false) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (mostrarRotulo) Text(rotulo, style = Letra.forte)
        BasicTextField(
            valor, aoMudar, Modifier.fillMaxWidth().onFocusChanged { focado = it.isFocused }.semantics { contentDescription = rotulo },
            textStyle = Letra.texto.copy(color = cores.texto), cursorBrush = SolidColor(cores.foco), singleLine = linhas == 1, minLines = linhas,
            maxLines = if (linhas == 1) 1 else maxLinhas,
            keyboardOptions = KeyboardOptions(
                capitalization = if (busca) KeyboardCapitalization.None else KeyboardCapitalization.Sentences,
                imeAction = if (busca) ImeAction.Search else if (linhas == 1) ImeAction.Done else ImeAction.Default,
            ),
            keyboardActions = KeyboardActions(onSearch = { foco.clearFocus() }, onDone = { foco.clearFocus() }),
            decorationBox = { campo ->
                Row(
                    Modifier.fillMaxWidth().clip(Canto.botao).background(cores.cartao).border(if (focado) 2.dp else 1.dp, if (focado) cores.foco else cores.borda, Canto.botao)
                        .heightIn(min = 46.dp).padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = if (linhas == 1) Alignment.CenterVertically else Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (icone != null) Desenho(icone, cor = cores.texto3)
                    Box(Modifier.weight(1f)) {
                        if (valor.isEmpty()) Text(exemplo, color = cores.texto3, maxLines = if (linhas == 1) 1 else linhas)
                        campo()
                    }
                }
            },
        )
    }
}
