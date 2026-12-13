package com.lastro.core.data

import com.lastro.core.model.AssetKind
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull
import java.time.Instant

/**
 * Cotação crua como veio da fonte, na moeda do ativo (não necessariamente BRL).
 * [history] traz os fechamentos do período pedido, do mais antigo ao mais novo.
 */
data class MarketQuote(
    val symbol: String,
    val name: String?,
    val currency: String,
    val price: Double,
    val previousClose: Double?,
    val marketTimeMillis: Long?,
    val history: List<Double> = emptyList(),
    val source: String = "Yahoo Finance",
)

/**
 * Código na brapi.dev (só B3), ou null para cripto, renda fixa e papéis de outras bolsas.
 * A brapi é a reserva quando o Yahoo falha e o usuário cadastrou um token.
 */
internal fun brapiSymbol(ticker: String, kind: AssetKind): String? {
    val t = ticker.trim().uppercase().replace(" ", "")
    if (t.isEmpty() || kind == AssetKind.CRYPTO || !kind.isQuotable) return null
    return when {
        t.endsWith(".SA") -> t.removeSuffix(".SA")
        t.contains('.') || t.contains('-') || t.contains('=') -> null
        YahooQuoteRepository.isB3(t) -> t
        else -> null
    }
}

internal object QuoteParsing {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private fun JsonElement?.obj(): JsonObject? = this as? JsonObject
    private fun JsonElement?.arr(): JsonArray? = this as? JsonArray
    private fun JsonElement?.num(): Double? = (this as? JsonPrimitive)?.takeIf { it !is JsonNull }?.doubleOrNull
    private fun JsonElement?.str(): String? =
        (this as? JsonPrimitive)?.takeIf { it !is JsonNull && it.isString }?.content?.takeIf { it.isNotBlank() }

    /**
     * Lê a resposta de `query1.finance.yahoo.com/v8/finance/chart/{símbolo}`.
     * Devolve null quando o símbolo não existe ou não tem preço.
     */
    fun yahooChart(body: String): MarketQuote? {
        val root = runCatching { json.parseToJsonElement(body) }.getOrNull().obj() ?: return null
        val result = root["chart"].obj()?.get("result").arr()?.firstOrNull().obj() ?: return null
        val meta = result["meta"].obj() ?: return null
        val closes = result["indicators"].obj()?.get("quote").arr()?.firstOrNull().obj()
            ?.get("close").arr()?.mapNotNull { it.num() }.orEmpty()
        val price = meta["regularMarketPrice"].num() ?: closes.lastOrNull() ?: return null
        if (price <= 0.0) return null
        return MarketQuote(
            symbol = meta["symbol"].str() ?: "",
            name = meta["longName"].str() ?: meta["shortName"].str(),
            currency = meta["currency"].str() ?: "BRL",
            price = price,
            previousClose = meta["previousClose"].num() ?: meta["chartPreviousClose"].num(),
            marketTimeMillis = (meta["regularMarketTime"] as? JsonPrimitive)?.longOrNull?.times(1000),
            history = closes,
        )
    }

    /** Lê a resposta de `brapi.dev/api/quote/{código}`. */
    fun brapiQuote(body: String): MarketQuote? {
        val root = runCatching { json.parseToJsonElement(body) }.getOrNull().obj() ?: return null
        val r = root["results"].arr()?.firstOrNull().obj() ?: return null
        val price = r["regularMarketPrice"].num() ?: return null
        if (price <= 0.0) return null
        val time = r["regularMarketTime"].let { t ->
            t.str()?.let { s -> runCatching { Instant.parse(s).toEpochMilli() }.getOrNull() }
                ?: (t as? JsonPrimitive)?.longOrNull?.times(1000)
        }
        return MarketQuote(
            symbol = r["symbol"].str() ?: "",
            name = r["longName"].str() ?: r["shortName"].str(),
            currency = r["currency"].str()?.uppercase() ?: "BRL",
            price = price,
            previousClose = r["regularMarketPreviousClose"].num(),
            marketTimeMillis = time,
            source = "brapi",
        )
    }
}
