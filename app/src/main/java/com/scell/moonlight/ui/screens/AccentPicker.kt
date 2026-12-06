package com.scell.moonlight.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scell.moonlight.player.AppSettings
import com.scell.moonlight.ui.theme.AccentPalette
import com.scell.moonlight.ui.theme.LocalTint

/** Settings > Colours: pick the accent colour (a swatch or your own #RRGGBB), or go back to the default. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun AccentPicker() {
    val tint = LocalTint.current
    var hex by remember { mutableStateOf("") }
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Text("Accent colour", color = tint.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Text("Buttons, switches and highlights. Overrides the cover colour for these.", color = tint.muted, fontSize = 12.sp)
        FlowRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                "Default", color = if (AppSettings.accentColor == 0) tint.accent else tint.text, fontSize = 13.sp,
                modifier = Modifier.clip(CircleShape).border(1.dp, tint.text.copy(alpha = 0.35f), CircleShape)
                    .clickable(role = Role.Button) { AppSettings.changeAccentColor(0) }.padding(horizontal = 14.dp, vertical = 10.dp),
            )
            AccentPalette.presets.forEach { sw ->
                val on = AppSettings.accentColor == sw.argb
                androidx.compose.foundation.layout.Box(
                    Modifier.size(40.dp).clip(CircleShape).background(Color(sw.argb))
                        .border(if (on) 3.dp else 0.dp, tint.text, CircleShape)
                        .clickable(role = Role.Button) { AppSettings.changeAccentColor(sw.argb) },
                )
            }
        }
        BasicTextField(
            value = hex, onValueChange = { hex = it.take(7); AccentPalette.parse(it)?.let { c -> AppSettings.changeAccentColor(c) } }, singleLine = true,
            textStyle = TextStyle(color = tint.text, fontSize = 16.sp), cursorBrush = SolidColor(tint.accent),
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(10.dp)).background(tint.text.copy(alpha = 0.10f)).padding(horizontal = 12.dp, vertical = 12.dp),
            decorationBox = { inner -> if (hex.isEmpty()) Text("Your own colour, e.g. #B06AF0", color = tint.muted, fontSize = 16.sp); inner() },
        )
    }
}
