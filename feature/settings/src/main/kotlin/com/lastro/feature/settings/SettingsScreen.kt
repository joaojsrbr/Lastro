package com.lastro.feature.settings

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import com.lastro.core.data.AutoBackupManager
import com.lastro.core.designsystem.Format
import com.lastro.core.designsystem.component.ConfirmDialog
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Folder
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lastro.core.designsystem.component.AccentPicker
import com.lastro.core.designsystem.component.CategoryGlyph
import com.lastro.core.designsystem.component.LastroCard
import com.lastro.core.designsystem.component.ThemeModePicker
import com.lastro.core.designsystem.component.enterAnimation
import com.lastro.core.designsystem.component.LastroIcons
import com.lastro.core.designsystem.component.LastroSwitch
import com.lastro.core.designsystem.component.LedgerRow
import com.lastro.core.designsystem.component.MoneyText
import com.lastro.core.designsystem.component.ScreenHeader
import com.lastro.core.designsystem.component.SectionHeader
import com.lastro.core.designsystem.component.SettingRow
import com.lastro.core.designsystem.theme.LastroColors
import com.lastro.core.model.Account
import com.lastro.core.model.Category
import com.lastro.core.model.CategoryKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

private sealed interface SettingsSheet {
    data class EditAccount(val account: Account?) : SettingsSheet
    data class EditCategory(val category: Category?) : SettingsSheet
    data object QuoteToken : SettingsSheet
}

@Composable
internal fun SettingsEntry(onOpenReports: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var sheet by remember { mutableStateOf<SettingsSheet?>(null) }
    var showAllCategories by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }

    val exportJson = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            val ok = writeText(context, uri, viewModel.exportJson())
            if (ok) viewModel.onManualBackupSaved()
            viewModel.notify(if (ok) "Backup salvo." else "Não foi possível salvar o arquivo.")
        }
    }
    val exportCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) scope.launch {
            val ok = writeText(context, uri, "﻿" + viewModel.exportCsv())
            viewModel.notify(if (ok) "CSV exportado." else "Não foi possível salvar o arquivo.")
        }
    }
    val importJson = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val text = readText(context, uri)
            if (text != null) viewModel.startRestore(text) else viewModel.notify("Não foi possível ler o arquivo.")
        }
    }
    val pickBackupFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) viewModel.chooseBackupFolder(uri)
    }

    val biometricAvailable = remember {
        BiometricManager.from(context).canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL,
        ) == BiometricManager.BIOMETRIC_SUCCESS
    }

    LazyColumn(
        Modifier.fillMaxSize().background(LastroColors.Background),
        contentPadding = PaddingValues(bottom = 150.dp),
    ) {
        item { ScreenHeader("Mais", subtitle = "Contas, categorias, aparência e dados") }

        // Aparência
        item {
            SectionHeader("Aparência", Modifier.padding(horizontal = 20.dp))
            LastroCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp).enterAnimation(1)) {
                Text("Tema", style = MaterialTheme.typography.titleSmall, color = LastroColors.Ink)
                Spacer(Modifier.height(10.dp))
                ThemeModePicker(selected = state.settings.themeMode, onSelect = viewModel::setThemeMode)
                Spacer(Modifier.height(18.dp))
                Text("Cor de destaque", style = MaterialTheme.typography.titleSmall, color = LastroColors.Ink)
                Spacer(Modifier.height(10.dp))
                AccentPicker(selected = state.settings.accent, onSelect = viewModel::setAccent)
            }
            Spacer(Modifier.height(12.dp))
        }

        // Contas
        item {
            SectionHeader("Contas", Modifier.padding(horizontal = 20.dp), action = "Nova conta", onAction = { sheet = SettingsSheet.EditAccount(null) })
        }
        items(state.accounts, key = { "acc-${it.first.id}" }) { (account, balance) ->
            LedgerRow(
                icon = LastroIcons.category(accountIcon(account)),
                iconColor = Color(account.color),
                title = account.name,
                subtitle = accountTypeLabel(account.type) + if (account.archived) " · arquivada" else "",
                onClick = { sheet = SettingsSheet.EditAccount(account) },
            ) {
                MoneyText(balance, color = if (balance < 0) LastroColors.Expense else LastroColors.Ink)
            }
        }

        // Categorias
        item {
            Spacer(Modifier.height(12.dp))
            SectionHeader("Categorias", Modifier.padding(horizontal = 20.dp), action = "Nova", onAction = { sheet = SettingsSheet.EditCategory(null) })
        }
        val cats = if (showAllCategories) state.categories else state.categories.take(6)
        items(cats, key = { "cat-${it.id}" }) { c ->
            SettingRow(
                title = c.name,
                subtitle = if (c.kind == CategoryKind.EXPENSE) "Despesa" else "Receita",
                onClick = { sheet = SettingsSheet.EditCategory(c) },
                trailing = { CategoryGlyph(LastroIcons.category(c.icon), Color(c.color), size = 32.dp) },
            )
        }
        if (state.categories.size > 6) {
            item {
                SettingRow(
                    title = if (showAllCategories) "Mostrar menos" else "Ver todas (${state.categories.size})",
                    onClick = { showAllCategories = !showAllCategories },
                )
            }
        }

        // Preferências
        item {
            Spacer(Modifier.height(12.dp))
            SectionHeader("Privacidade", Modifier.padding(horizontal = 20.dp))
            SettingRow(
                title = "Bloquear com biometria",
                subtitle = if (biometricAvailable) "Pede digital, rosto ou PIN ao abrir" else "Configure uma trava de tela no Android primeiro",
                icon = Icons.Rounded.Fingerprint,
                trailing = {
                    LastroSwitch(checked = state.settings.lockEnabled, onCheckedChange = { on ->
                        if (!on || biometricAvailable) viewModel.setLock(on) else viewModel.notify("Nenhuma biometria ou PIN configurado.")
                    })
                },
            )
            SettingRow(
                title = "Modo discreto",
                subtitle = "Esconde valores — útil em público",
                icon = Icons.Rounded.VisibilityOff,
                trailing = { LastroSwitch(checked = state.settings.hideValues, onCheckedChange = viewModel::setHideValues) },
            )
        }

        // Backup automático
        item {
            val s = state.settings
            Spacer(Modifier.height(12.dp))
            SectionHeader("Backup", Modifier.padding(horizontal = 20.dp))
            SettingRow(
                title = "Backup automático diário",
                subtitle = when {
                    s.autoBackupFolder == null -> "Escolha uma pasta (pode ser do Google Drive) para guardar uma cópia todo dia"
                    s.autoBackupFailed -> "A última tentativa falhou. Escolha a pasta de novo."
                    s.autoBackupEnabled -> "Ligado · último backup ${lastBackupLabel(s.lastBackupMillis)}"
                    else -> "Desligado · último backup ${lastBackupLabel(s.lastBackupMillis)}"
                },
                icon = Icons.Rounded.CloudSync,
                trailing = {
                    LastroSwitch(checked = s.autoBackupEnabled && s.autoBackupFolder != null, onCheckedChange = { on ->
                        if (on && s.autoBackupFolder == null) pickBackupFolder.launch(null) else viewModel.setAutoBackup(on)
                    })
                },
            )
            SettingRow(
                title = if (s.autoBackupFolder == null) "Escolher pasta do backup" else "Pasta do backup",
                subtitle = s.autoBackupFolder?.let { folderLabel(it) } ?: "Nenhuma pasta escolhida",
                icon = Icons.Rounded.Folder,
                onClick = { pickBackupFolder.launch(null) },
            )
            if (s.autoBackupFolder != null) {
                SettingRow(
                    title = if (state.backupRunning) "Salvando backup…" else "Fazer backup agora",
                    subtitle = "Guarda as últimas ${AutoBackupManager.KEEP} cópias diárias na pasta",
                    icon = Icons.Rounded.Backup,
                    onClick = { if (!state.backupRunning) viewModel.backupNow() },
                )
            }
        }

        // Cotações
        item {
            Spacer(Modifier.height(12.dp))
            SectionHeader("Cotações", Modifier.padding(horizontal = 20.dp))
            SettingRow(
                title = "Fonte das cotações",
                subtitle = if (state.settings.brapiToken.isNullOrBlank()) {
                    "Yahoo Finance, grátis e sem cadastro. Toque para adicionar um token da brapi como reserva."
                } else {
                    "Yahoo Finance, com a brapi.dev como reserva (token salvo)"
                },
                icon = Icons.AutoMirrored.Rounded.ShowChart,
                onClick = { sheet = SettingsSheet.QuoteToken },
            )
        }

        // Dados
        item {
            Spacer(Modifier.height(12.dp))
            SectionHeader("Dados", Modifier.padding(horizontal = 20.dp))
            SettingRow(title = "Relatórios", subtitle = "Mês a mês, categorias e patrimônio", icon = Icons.Rounded.BarChart, onClick = onOpenReports)
            SettingRow(
                title = "Exportar backup",
                subtitle = "Arquivo JSON com tudo · ${state.transactionCount} lançamentos",
                icon = Icons.Rounded.FileUpload,
                onClick = { exportJson.launch("lastro-backup-${LocalDate.now()}.json") },
            )
            SettingRow(
                title = "Restaurar backup",
                subtitle = "Mostra o conteúdo do arquivo e pede confirmação",
                icon = Icons.Rounded.FileDownload,
                onClick = { importJson.launch(arrayOf("application/json", "application/octet-stream", "text/plain")) },
            )
            SettingRow(
                title = "Exportar CSV",
                subtitle = "Planilha de lançamentos (Excel, Sheets)",
                icon = Icons.Rounded.TableChart,
                onClick = { exportCsv.launch("lastro-lancamentos-${LocalDate.now()}.csv") },
            )
        }

        item {
            HorizontalDivider(color = LastroColors.Line, modifier = Modifier.padding(20.dp))
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                Text("Lastro", style = MaterialTheme.typography.titleLarge, color = LastroColors.Ink)
                Text(
                    "Seus dados ficam só neste aparelho. Para buscar cotações, o app envia apenas os códigos dos ativos (ex.: PETR4) ao Yahoo Finance ou à brapi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = LastroColors.Muted,
                )
            }
        }
    }

    when (val s = sheet) {
        is SettingsSheet.EditAccount -> AccountSheet(
            account = s.account,
            onSave = { viewModel.saveAccount(it); sheet = null },
            onDelete = { viewModel.deleteAccount(it); sheet = null },
            onDismiss = { sheet = null },
        )
        is SettingsSheet.EditCategory -> CategorySheet(
            category = s.category,
            onSave = { viewModel.saveCategory(it); sheet = null },
            onDelete = { viewModel.deleteCategory(it); sheet = null },
            onDismiss = { sheet = null },
        )
        SettingsSheet.QuoteToken -> QuoteTokenSheet(
            current = state.settings.brapiToken,
            onSave = { viewModel.setBrapiToken(it); sheet = null },
            onDismiss = { sheet = null },
        )
        null -> Unit
    }

    state.pendingRestore?.let { pending ->
        val p = pending.preview
        ConfirmDialog(
            title = "Substituir todos os dados?",
            text = buildString {
                append("O backup de ${Format.fullDate(p.exportedAtEpochDay)} tem ${p.transactions} lançamentos, ")
                append("${p.accounts} contas e ${p.assets} ativos. ")
                append("Ele vai substituir tudo o que está no app agora (${state.transactionCount} lançamentos). ")
                append(
                    if (state.settings.autoBackupFolder != null) {
                        "Antes, uma cópia dos dados atuais será salva na sua pasta de backup."
                    } else {
                        "Os dados atuais não poderão ser recuperados. Se quiser, exporte um backup antes."
                    },
                )
            },
            confirmLabel = "Substituir",
            onConfirm = viewModel::confirmRestore,
            onDismiss = viewModel::cancelRestore,
        )
    }
}

/** "hoje às 14:32", "ontem às 09:10", "há 5 dias" ou "nunca". */
private fun lastBackupLabel(millis: Long?): String {
    if (millis == null) return "nunca"
    val zone = ZoneId.systemDefault()
    val at = Instant.ofEpochMilli(millis).atZone(zone)
    val days = ChronoUnit.DAYS.between(at.toLocalDate(), LocalDate.now(zone))
    val time = at.format(DateTimeFormatter.ofPattern("HH:mm"))
    return when (days) {
        0L -> "hoje às $time"
        1L -> "ontem às $time"
        else -> "há $days dias"
    }
}

/** Nome legível da pasta escolhida no seletor do Android (ex.: "Documents/Lastro"). */
private fun folderLabel(uri: String): String = runCatching {
    val id = DocumentsContract.getTreeDocumentId(Uri.parse(uri))
    id.substringAfter(':').ifBlank { id.substringBefore(':') }.ifBlank { "Pasta escolhida" }
}.getOrDefault("Pasta escolhida")

private suspend fun writeText(context: Context, uri: Uri, text: String): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(text.toByteArray(Charsets.UTF_8)) } != null
    }.getOrDefault(false)
}

private suspend fun readText(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
    runCatching {
        context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
    }.getOrNull()
}
