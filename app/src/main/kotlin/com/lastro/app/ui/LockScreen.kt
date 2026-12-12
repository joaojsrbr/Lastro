package com.lastro.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lastro.core.designsystem.component.PrimaryButton
import com.lastro.core.designsystem.theme.LastroColors
import com.lastro.core.designsystem.theme.LastroType

@Composable
fun LockScreen(onUnlock: () -> Unit) {
    LaunchedEffect(Unit) { onUnlock() }
    Column(
        Modifier.fillMaxSize().background(LastroColors.Background).navigationBarsPadding().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("Lastro", style = LastroType.Hero, color = LastroColors.Ink)
        Spacer(Modifier.height(8.dp))
        Text("Seus números estão protegidos.", style = MaterialTheme.typography.bodyMedium, color = LastroColors.Muted)
        Spacer(Modifier.height(48.dp))
        Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = LastroColors.Accent, modifier = Modifier.size(56.dp))
        Spacer(Modifier.height(48.dp))
        PrimaryButton("Desbloquear", onUnlock, Modifier.fillMaxWidth())
    }
}
