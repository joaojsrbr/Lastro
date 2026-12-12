package com.lastro.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backspace
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.lastro.core.designsystem.Format
import com.lastro.core.designsystem.theme.LastroColors
import com.lastro.core.designsystem.theme.LastroFonts
import java.time.Instant
import java.time.ZoneOffset

@Composable
fun lastroFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = LastroColors.Ink,
    unfocusedTextColor = LastroColors.Ink,
    focusedBorderColor = LastroColors.Accent,
    unfocusedBorderColor = LastroColors.Line,
    focusedLabelColor = LastroColors.Accent,
    unfocusedLabelColor = LastroColors.Muted,
    cursorColor = LastroColors.Accent,
    focusedContainerColor = Color.Transparent,
    unfocusedContainerColor = Color.Transparent,
)

@Composable
fun LastroTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = singleLine,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(14.dp),
        colors = lastroFieldColors(),
        modifier = modifier.fillMaxWidth(),
    )
}

/** Campo de valor no estilo app de banco: digita 1,2,3 → R$ 1,23. */
@Composable
fun MoneyField(cents: Long, onChange: (Long) -> Unit, label: String, modifier: Modifier = Modifier) {
    val text = "R$ " + Format.amount(cents)
    OutlinedTextField(
        value = TextFieldValue(text, selection = TextRange(text.length)),
        onValueChange = { v -> onChange(Format.digitsToCents(v.text)) },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = LastroFonts.Mono),
        shape = RoundedCornerShape(14.dp),
        colors = lastroFieldColors(),
        modifier = modifier.fillMaxWidth(),
    )
}

/** Teclado numérico próprio do editor de lançamentos. */
@Composable
fun AmountKeypad(onDigits: (String) -> Unit, onBackspace: () -> Unit, modifier: Modifier = Modifier) {
    val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("00", "0", "⌫"))
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { key ->
                    Box(
                        Modifier
                            .weight(1f)
                            .height(54.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(LastroColors.Surface)
                            .clickable { if (key == "⌫") onBackspace() else onDigits(key) },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (key == "⌫") {
                            Icon(Icons.Rounded.Backspace, contentDescription = "Apagar", tint = LastroColors.Muted)
                        } else {
                            Text(key, style = MaterialTheme.typography.headlineMedium, color = LastroColors.Ink)
                        }
                    }
                }
            }
        }
    }
}

/** Folha inferior simples (Dialog alinhado embaixo) para formulários. */
@Composable
fun LastroSheet(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val scrimSource = remember { MutableInteractionSource() }
        val sheetSource = remember { MutableInteractionSource() }
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(interactionSource = scrimSource, indication = null, onClick = onDismiss)
                .imePadding(),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clickable(interactionSource = sheetSource, indication = null, onClick = {})
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(LastroColors.Surface)
                    .border(1.dp, LastroColors.Line, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    Modifier.align(Alignment.CenterHorizontally).size(width = 36.dp, height = 4.dp)
                        .clip(RoundedCornerShape(50)).background(LastroColors.Line),
                )
                Text(title, style = MaterialTheme.typography.headlineMedium, color = LastroColors.Ink)
                content()
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorPicker(selected: Long, onSelect: (Long) -> Unit, modifier: Modifier = Modifier) {
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        LastroColors.Palette.forEach { c ->
            val on = c == selected
            Box(
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(c))
                    .border(if (on) 3.dp else 0.dp, if (on) LastroColors.Ink else Color.Transparent, CircleShape)
                    .clickable { onSelect(c) },
                contentAlignment = Alignment.Center,
            ) {
                if (on) Icon(Icons.Rounded.Check, contentDescription = null, tint = LastroColors.OnAccent, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IconPicker(selected: String, color: Color, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LastroIcons.categories.forEach { (key, vector) ->
            val on = key == selected
            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (on) color.copy(alpha = 0.22f) else LastroColors.SurfaceHigh)
                    .border(1.dp, if (on) color else Color.Transparent, CircleShape)
                    .clickable { onSelect(key) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(vector, contentDescription = key, tint = if (on) color else LastroColors.Muted, modifier = Modifier.size(20.dp))
            }
        }
    }
}

/** Campo de data que abre o DatePicker do Material 3. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(epochDay: Long, onChange: (Long) -> Unit, label: String, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .border(1.dp, LastroColors.Line, shape)
            .clickable { open = true }
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = LastroColors.Muted)
        Text(Format.fullDate(epochDay), style = MaterialTheme.typography.bodyLarge, color = LastroColors.Ink)
    }
    if (open) {
        LastroDatePickerDialog(epochDay = epochDay, onPick = { onChange(it); open = false }, onDismiss = { open = false })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LastroDatePickerDialog(epochDay: Long, onPick: (Long) -> Unit, onDismiss: () -> Unit) {
    val state = rememberDatePickerState(initialSelectedDateMillis = epochDay * 86_400_000L)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                val millis = state.selectedDateMillis
                if (millis != null) {
                    onPick(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay())
                } else {
                    onDismiss()
                }
            }) { Text("OK", color = LastroColors.Accent) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar", color = LastroColors.Muted) } },
        colors = DatePickerDefaults.colors(containerColor = LastroColors.Surface),
    ) {
        DatePicker(
            state = state,
            colors = DatePickerDefaults.colors(
                containerColor = LastroColors.Surface,
                selectedDayContainerColor = LastroColors.Accent,
                selectedDayContentColor = LastroColors.OnAccent,
                todayDateBorderColor = LastroColors.Accent,
                todayContentColor = LastroColors.Accent,
            ),
        )
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = true,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LastroColors.SurfaceHigh,
        title = { Text(title, style = MaterialTheme.typography.titleLarge, color = LastroColors.Ink) },
        text = { Text(text, style = MaterialTheme.typography.bodyMedium, color = LastroColors.Muted) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmLabel, color = if (destructive) LastroColors.Expense else LastroColors.Accent)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar", color = LastroColors.Muted) } },
    )
}

/** Seletor genérico em pílulas (ex.: conta, tipo de ativo). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> ChoiceGroup(
    options: List<T>,
    selected: T?,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { o -> Pill(text = label(o), selected = o == selected, onClick = { onSelect(o) }) }
    }
}

@Composable
fun FieldLabel(text: String) {
    Spacer(Modifier.height(2.dp))
    Text(text, style = MaterialTheme.typography.labelMedium, color = LastroColors.Muted)
}
