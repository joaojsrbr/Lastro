package com.lastro.core.designsystem.component

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lastro.core.designsystem.theme.LastroColors
import com.lastro.core.designsystem.theme.accentLabel
import com.lastro.core.designsystem.theme.accentPreview
import com.lastro.core.model.AccentChoice
import com.lastro.core.model.ThemeMode

/** Bolinhas de cor de destaque com nome embaixo. */
@Composable
fun AccentPicker(selected: AccentChoice, onSelect: (AccentChoice) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        AccentChoice.entries.forEach { choice ->
            val on = choice == selected
            val ring by animateDpAsState(if (on) 3.dp else 0.dp, LastroMotion.bouncy(), label = "accentRing")
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier
                        .size(46.dp)
                        .bounceClick(pressed = 0.85f) { onSelect(choice) }
                        .clip(CircleShape)
                        .background(accentPreview(choice))
                        .border(ring, if (on) LastroColors.Ink else Color.Transparent, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (on) Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    accentLabel(choice),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (on) LastroColors.Ink else LastroColors.Muted,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** Seletor Automático / Claro / Escuro. */
@Composable
fun ThemeModePicker(selected: ThemeMode, onSelect: (ThemeMode) -> Unit, modifier: Modifier = Modifier) {
    Segmented(
        options = listOf("Automático", "Claro", "Escuro"),
        selected = ThemeMode.entries.indexOf(selected),
        onSelect = { onSelect(ThemeMode.entries[it]) },
        modifier = modifier,
    )
}
