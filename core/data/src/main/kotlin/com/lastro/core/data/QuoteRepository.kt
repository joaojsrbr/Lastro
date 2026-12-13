package com.lastro.core.data

import com.lastro.core.model.Asset
import com.lastro.core.model.AssetKind
import com.lastro.core.model.todayEpochDay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import javax.inject.Inject
import kotlin.math.roundToLong

/** Cotação ao vivo de um ativo, já convertida para reais. */
data class Quote(
    /** Código como o usuário vê (PETR4, MXRF11, BTC, AAPL). */
    val ticker: String,
    val name: String,
    /** Preço por unidade em centavos de real. */
    val priceCents: Long,
    /** Variação do dia (0.012 = +1,2%), quando disponível. */
    val changePct: Double?,
    /** Moeda original da cotação (BRL, USD…). */
    val currency: String,
    val fetchedAtMillis: Long,
)

/** Resultado da busca de ativos. */
data class QuoteHit(
    val ticker: String,
    val name: String,
    val kind: AssetKind,
)

data class QuoteRefresh(val updated: Int, val failed: List<String>)

/**
 * Cotações reais de ações, FIIs, ETFs, BDRs, ações dos EUA e cripto.
 * Tesouro e renda fixa não têm cotação pública e continuam manuais.
 */
interface QuoteRepository {
    suspend fun search(query: String): Result<List<QuoteHit>>
    suspend fun quote(ticker: String, kind: AssetKind): Result<Quote>

    /** Busca a cotação de todos os ativos cotáveis da carteira e grava o preço de hoje. */
    suspend fun refreshPortfolio(): QuoteRefresh
}

/** Ativos que têm cotação em bolsa. */
val AssetKind.isQuotable: Boolean
    get() = this != AssetKind.TREASURY && this != AssetKind.FIXED_INCOME

/**
 * Usa os endpoints públicos do Yahoo Finance (sem chave): `v8/finance/chart`
 * para o preço e `v1/finance/search` para a busca. Papéis da B3 ganham o
 * sufixo `.SA`; cripto é cotada direto em reais (`BTC-BRL`); o que vier em
 * outra moeda é convertido pelo câmbio do momento (`USDBRL=X`).
 */
internal class YahooQuoteRepository @Inject constructor(
    private val investments: InvestmentRepository,
) : QuoteRepository {

    private val json = Json { ignoreUnknownKeys = true }
    private val cache = mutableMapOf<String, Quote>()
    private val cacheLock = Mutex()

    override suspend fun search(query: String): Result<List<QuoteHit>> = runCatching {
        val q = query.trim()
        if (q.length < 2) return@runCatching emptyList()
        val url = "$SEARCH_HOST/v1/finance/search?q=${enc(q)}&quotesCount=12&newsCount=0&listsCount=0&lang=pt-BR&region=BR"
        val root = json.parseToJsonElement(get(url)).jsonObject
        val quotes = root["quotes"] as? JsonArray ?: return@runCatching emptyList()
        quotes.mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            val symbol = o.str("symbol") ?: return@mapNotNull null
            val type = o.str("quoteType") ?: ""
            val name = o.str("longname") ?: o.str("shortname") ?: symbol
            hitFor(symbol, type, name)
        }
            .distinctBy { it.ticker }
            // Papéis brasileiros primeiro: é o que a maioria procura.
            .sortedBy { if (it.kind == AssetKind.CRYPTO || isB3(it.ticker)) 0 else 1 }
    }

    override suspend fun quote(ticker: String, kind: AssetKind): Result<Quote> = runCatching {
        require(kind.isQuotable) { "Este tipo de ativo não tem cotação em bolsa" }
        val symbol = yahooSymbol(ticker, kind)
        cacheLock.withLock { cache[symbol] }?.let { cached ->
            if (System.currentTimeMillis() - cached.fetchedAtMillis < CACHE_MILLIS) return@runCatching cached
        }
        val meta = chartMeta(symbol)
        val price = meta.num("regularMarketPrice") ?: throw IOException("Sem preço para $ticker")
        val previous = meta.num("chartPreviousClose") ?: meta.num("previousClose")
        val currency = meta.str("currency")?.uppercase() ?: "BRL"
        // Ações de Londres vêm em pence (GBp): ajusta para libra.
        val (unitPrice, baseCurrency) = if (currency == "GBP" && meta.str("currency") == "GBp") price / 100 to "GBP" else price to currency
        val rate = if (baseCurrency == "BRL") 1.0 else fxToBrl(baseCurrency)
        val quote = Quote(
            ticker = ticker.uppercase(),
            name = meta.str("longName") ?: meta.str("shortName") ?: ticker.uppercase(),
            priceCents = (unitPrice * rate * 100).roundToLong(),
            changePct = previous?.takeIf { it > 0 }?.let { (price - it) / it },
            currency = baseCurrency,
            fetchedAtMillis = System.currentTimeMillis(),
        )
        cacheLock.withLock { cache[symbol] = quote }
        quote
    }

    override suspend fun refreshPortfolio(): QuoteRefresh {
        val assets = investments.assets.first().filter { it.kind.isQuotable }
        var updated = 0
        val failed = mutableListOf<String>()
        val today = todayEpochDay()
        for (asset in assets) {
            quote(asset.ticker, asset.kind)
                .onSuccess { investments.updatePrice(asset.id, it.priceCents, today); updated++ }
                .onFailure { failed += asset.ticker }
        }
        return QuoteRefresh(updated, failed)
    }

    private suspend fun fxToBrl(currency: String): Double =
        chartMeta("${currency}BRL=X").num("regularMarketPrice") ?: throw IOException("Sem câmbio para $currency")

    private suspend fun chartMeta(symbol: String): JsonObject {
        val path = "/v8/finance/chart/${enc(symbol)}?range=1d&interval=1d"
        val body = try {
            get(CHART_HOST + path)
        } catch (e: IOException) {
            get(CHART_HOST_FALLBACK + path)
        }
        val chart = json.parseToJsonElement(body).jsonObject["chart"]?.jsonObject
            ?: throw IOException("Resposta inesperada")
        val result = chart["result"] as? JsonArray
        if (result.isNullOrEmpty()) throw IOException("Ativo $symbol não encontrado")
        return result[0].jsonObject["meta"]?.jsonObject ?: throw IOException("Resposta inesperada")
    }

    private suspend fun get(url: String): String = withContext(Dispatchers.IO) {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = TIMEOUT
            conn.readTimeout = TIMEOUT
            // Sem um User-Agent de navegador o Yahoo recusa a requisição.
            conn.setRequestProperty("User-Agent", USER_AGENT)
            conn.setRequestProperty("Accept", "application/json")
            val code = conn.responseCode
            if (code == 404) throw IOException("Ativo não encontrado")
            if (code !in 200..299) throw IOException("Serviço de cotação indisponível ($code)")
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        private const val CHART_HOST = "https://query1.finance.yahoo.com"
        private const val CHART_HOST_FALLBACK = "https://query2.finance.yahoo.com"
        private const val SEARCH_HOST = "https://query2.finance.yahoo.com"
        private const val USER_AGENT = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36"
        private const val TIMEOUT = 10_000
        private const val CACHE_MILLIS = 60_000L

        private val b3Ticker = Regex("^[A-Z]{4}\\d{1,2}[A-Z]?$")

        fun isB3(ticker: String) = b3Ticker.matches(ticker.uppercase())

        /** PETR4 → PETR4.SA, BTC → BTC-BRL, AAPL → AAPL. */
        fun yahooSymbol(ticker: String, kind: AssetKind): String {
            val t = ticker.trim().uppercase()
            return when {
                kind == AssetKind.CRYPTO -> if (t.contains('-')) t else "$t-BRL"
                t.contains('.') || t.contains('=') || t.startsWith("^") -> t
                isB3(t) -> "$t.SA"
                else -> t
            }
        }

        fun hitFor(symbol: String, quoteType: String, name: String): QuoteHit? {
            val s = symbol.uppercase()
            return when (quoteType.uppercase()) {
                "CRYPTOCURRENCY" -> QuoteHit(s.substringBefore('-'), name.substringBefore(" USD").substringBefore(" BRL"), AssetKind.CRYPTO)
                "EQUITY", "ETF", "MUTUALFUND" -> {
                    val ticker = s.removeSuffix(".SA")
                    if (ticker.contains('.')) return null // outras bolsas fora do Brasil/EUA
                    val kind = when {
                        quoteType.equals("ETF", true) -> AssetKind.ETF
                        isB3(ticker) && ticker.endsWith("11") && looksLikeFii(name) -> AssetKind.REIT
                        isB3(ticker) && ticker.endsWith("11") && name.contains("ETF", true) -> AssetKind.ETF
                        else -> AssetKind.STOCK
                    }
                    QuoteHit(ticker, name, kind)
                }
                else -> null
            }
        }

        private fun looksLikeFii(name: String): Boolean {
            val n = name.uppercase()
            return listOf("FII", "FDO", "FUNDO", "IMOB", "REAL ESTATE", "RECEBIVEIS", "RECEBÍVEIS").any { n.contains(it) }
        }

        private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

        private fun JsonObject.str(key: String): String? = (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.content
        private fun JsonObject.num(key: String): Double? = (this[key] as? JsonPrimitive)?.doubleOrNull
    }
}

/** Atalho usado pela UI para cadastrar um ativo a partir de uma cotação. */
fun Quote.toAsset(kind: AssetKind, existing: Asset? = null): Asset = Asset(
    id = existing?.id ?: 0,
    ticker = ticker,
    name = existing?.name ?: name,
    kind = existing?.kind ?: kind,
    currentPrice = priceCents,
    priceUpdatedEpochDay = todayEpochDay(),
)
