package com.lastro.feature.portfolio

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.lastro.core.data.Quote
import com.lastro.core.data.isQuotable
import kotlinx.coroutines.delay
import androidx.compose.ui.text.input.KeyboardType
import com.lastro.core.designsystem.Format
import com.lastro.core.designsystem.component.ChoiceGroup
import com.lastro.core.designsystem.component.DateField
import com.lastro.core.designsystem.component.FieldLabel
import com.lastro.core.designsystem.component.LastroSheet
import com.lastro.core.designsystem.component.LastroTextField
import com.lastro.core.designsystem.component.MoneyField
import com.lastro.core.designsystem.component.PrimaryButton
import com.lastro.core.designsystem.component.SecondaryButton
import com.lastro.core.designsystem.theme.LastroColors
import com.lastro.core.model.Asset
import com.lastro.core.model.AssetKind
import com.lastro.core.model.Trade
import com.lastro.core.model.TradeSide
import com.lastro.core.model.todayEpochDay

@Composable
internal fun AssetSheet(
    asset: Asset?,
    onSave: (Asset) -> Unit,
    onDismiss: () -> Unit,
    lookup: suspend (String, AssetKind) -> Result<Quote>,
) {
    var ticker by remember { mutableStateOf(asset?.ticker ?: "") }
    var name by remember { mutableStateOf(asset?.name ?: "") }
    var kind by remember { mutableStateOf(asset?.kind ?: AssetKind.STOCK) }
    var price by remember { mutableLongStateOf(asset?.currentPrice ?: 0L) }
    var found by remember { mutableStateOf<Result<Quote>?>(null) }
    var searching by remember { mutableStateOf(false) }
    val live = kind.isQuotable

    // Consulta o código enquanto a pessoa digita (com uma pequena pausa).
    LaunchedEffect(ticker, kind) {
        found = null
        searching = false
        if (!live || ticker.trim().length < 2) return@LaunchedEffect
        delay(650)
        searching = true
        val r = lookup(ticker.trim(), kind)
        searching = false
        found = r
        r.getOrNull()?.let { q ->
            price = q.priceCents
            if (asset == null && name.isBlank()) name = q.name.take(60)
        }
    }

    LastroSheet(title = if (asset == null) "Novo ativo" else "Editar ativo", onDismiss = onDismiss) {
        FieldLabel("Tipo")
        ChoiceGroup(AssetKind.entries.toList(), kind, { kindLabel(it) }, { kind = it })
        LastroTextField(
            ticker,
            { ticker = it.take(20).uppercase() },
            when (kind) {
                AssetKind.CRYPTO -> "Código (ex.: BTC, ETH, SOL)"
                AssetKind.REIT -> "Código (ex.: MXRF11, HGLG11)"
                AssetKind.ETF -> "Código (ex.: BOVA11, IVVB11)"
                AssetKind.STOCK -> "Código (ex.: PETR4, ITUB4, AAPL)"
                AssetKind.TREASURY -> "Título (ex.: Tesouro IPCA+ 2035)"
                AssetKind.FIXED_INCOME -> "Nome (ex.: CDB Banco X 110% CDI)"
                AssetKind.OTHER -> "Nome ou código"
            },
        )
        if (live) LookupStatus(searching, found)
        LastroTextField(name, { name = it.take(60) }, "Nome (opcional)")
        if (!live || found?.isSuccess != true) {
            MoneyField(price, { price = it }, if (live) "Preço atual (se não houver cotação)" else "Preço atual por unidade")
        }
        PrimaryButton(
            "Salvar",
            onClick = {
                onSave(
                    Asset(
                        id = asset?.id ?: 0,
                        ticker = ticker.trim(),
                        name = name.trim().ifBlank { ticker.trim() },
                        kind = kind,
                        currentPrice = price,
                        priceUpdatedEpochDay = if (price != asset?.currentPrice) todayEpochDay() else asset?.priceUpdatedEpochDay,
                    ),
                )
            },
            enabled = ticker.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun LookupStatus(searching: Boolean, found: Result<Quote>?) {
    val q = found?.getOrNull()
    val (text, color) = when {
        searching -> "Buscando cotação…" to LastroColors.Muted
        q != null -> {
            val change = q.changePct?.let { "  " + Format.percent(it.toFloat()) } ?: ""
            "✓ ${q.name} · ${Format.money(q.priceCents)}$change" to LastroColors.Income
        }
        found != null -> "Não achamos cotação para este código agora. Confira o código ou informe o preço à mão." to LastroColors.Warning
        else -> "A cotação é buscada automaticamente na internet." to LastroColors.Faint
    }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(color.copy(alpha = 0.10f)).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = MaterialTheme.typography.bodySmall, color = color)
    }
}

@Composable
internal fun PriceSheet(current: Long, onSave: (Long) -> Unit, onDismiss: () -> Unit) {
    var price by remember { mutableLongStateOf(current) }
    LastroSheet(title = "Atualizar cotação", onDismiss = onDismiss) {
        MoneyField(price, { price = it }, "Preço por unidade hoje")
        PrimaryButton("Atualizar", { onSave(price) }, Modifier.fillMaxWidth(), enabled = price > 0)
    }
}

@Composable
internal fun TradeSheet(
    trade: Trade?,
    side: TradeSide,
    maxSell: Double,
    onSave: (Trade) -> Unit,
    onDelete: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val isIncome = side == TradeSide.INCOME
    var quantityText by remember { mutableStateOf(trade?.quantity?.let { Format.quantity(it) } ?: "") }
    var unitPrice by remember { mutableLongStateOf(trade?.unitPrice ?: 0L) }
    var fees by remember { mutableLongStateOf(trade?.fees ?: 0L) }
    var date by remember { mutableLongStateOf(trade?.epochDay ?: todayEpochDay()) }

    val quantity = if (isIncome) 1.0 else Format.parseDecimal(quantityText) ?: 0.0
    val title = when (side) {
        TradeSide.BUY -> if (trade == null) "Registrar compra" else "Editar compra"
        TradeSide.SELL -> if (trade == null) "Registrar venda" else "Editar venda"
        TradeSide.INCOME -> if (trade == null) "Registrar provento" else "Editar provento"
    }

    LastroSheet(title = title, onDismiss = onDismiss) {
        if (!isIncome) {
            LastroTextField(quantityText, { quantityText = it }, "Quantidade", keyboardType = KeyboardType.Decimal)
            if (side == TradeSide.SELL && trade == null) {
                Text("Disponível: ${Format.quantity(maxSell)}", style = MaterialTheme.typography.bodySmall, color = LastroColors.Muted)
            }
        }
        MoneyField(unitPrice, { unitPrice = it }, if (isIncome) "Valor recebido" else "Preço por unidade")
        if (!isIncome) MoneyField(fees, { fees = it }, "Taxas e corretagem")
        DateField(date, { date = it }, "Data")
        if (!isIncome && quantity > 0 && unitPrice > 0) {
            Text(
                "Total: ${Format.money(Math.round(quantity * unitPrice) + if (side == TradeSide.BUY) fees else -fees)}",
                style = MaterialTheme.typography.bodyMedium,
                color = LastroColors.Ink,
            )
        }
        PrimaryButton(
            "Salvar",
            onClick = {
                onSave(
                    Trade(
                        id = trade?.id ?: 0,
                        assetId = trade?.assetId ?: 0,
                        side = side,
                        quantity = quantity,
                        unitPrice = unitPrice,
                        fees = if (isIncome) 0 else fees,
                        epochDay = date,
                    ),
                )
            },
            enabled = quantity > 0 && unitPrice > 0,
            modifier = Modifier.fillMaxWidth(),
        )
        if (trade != null) {
            SecondaryButton("Excluir movimentação", { onDelete(trade.id) }, Modifier.fillMaxWidth(), color = LastroColors.Expense)
        }
    }
}
