package com.lastro.core.data

import android.content.Context
import com.lastro.core.model.Asset
import com.lastro.core.model.AssetKind
import com.lastro.core.model.todayEpochDay
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton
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
    /** Fechamento do pregão anterior em centavos de real (base da variação do dia). */
    val previousCloseCents: Long? = null,
    /** Símbolo na fonte (PETR4.SA, BTC-BRL…). */
    val symbol: String = ticker,
    val source: String = "Yahoo Finance",
)

/** Resultado da busca de ativos. */
data class QuoteHit(
    val ticker: String,
    val name: String,
    val kind: AssetKind,
)

data class QuoteRefresh(val updated: Int, val failed: List<String>)

/** Última cotação conhecida de um ativo da carteira (guardada no aparelho entre aberturas do app). */
@Serializable
data class LiveQuote(
    val assetId: Long,
    val symbol: String,
    /** Preço por unidade em centavos de real. */
    val price: Long,
    /** Fechamento anterior em centavos de real. */
    val previousClose: Long? = null,
    val fetchedAtMillis: Long,
    val source: String = "Yahoo Finance",
    val currency: String = "BRL",
) {
    val dayChangePerUnit: Long? get() = previousClose?.takeIf { it > 0 }?.let { price - it }
    val dayChangePct: Float? get() = previousClose?.takeIf { it > 0 }?.let { (price - it).toFloat() / it }
}

data class QuoteStatus(
    val refreshing: Boolean = false,
    val lastRefreshMillis: Long? = null,
    /** Ativos cotáveis que não puderam ser atualizados na última busca. */
    val failedAssetIds: Set<Long> = emptySet(),
    /** A última busca falhou inteira por falta de internet. */
    val offline: Boolean = false,
)

/** Período do gráfico de histórico de um ativo. */
enum class QuoteRange(val label: String, internal val yahooRange: String, internal val yahooInterval: String) {
    MONTH("1M", "1mo", "1d"),
    SEMESTER("6M", "6mo", "1d"),
    YEAR("1A", "1y", "1wk"),
    FIVE_YEARS("5A", "5y", "1mo"),
}

/**
 * Cotações reais de ações, FIIs, ETFs, BDRs, ações dos EUA e cripto.
 * Tesouro e renda fixa não têm cotação pública e continuam manuais.
 */
interface QuoteRepository {
    suspend fun search(query: String): Result<List<QuoteHit>>
    suspend fun quote(ticker: String, kind: AssetKind): Result<Quote>

    /** Busca a cotação de todos os ativos cotáveis da carteira e grava o preço de hoje. */
    suspend fun refreshPortfolio(): QuoteRefresh

    /** Como [refreshPortfolio], mas sem [force] só busca se a última atualização tiver mais de 10 minutos. */
    suspend fun refresh(force: Boolean)

    /** Cotação ao vivo de cada ativo da carteira, por id. */
    val liveQuotes: Flow<Map<Long, LiveQuote>>
    val status: StateFlow<QuoteStatus>

    /** Fechamentos do período em centavos de real, do mais antigo ao mais novo; null se indisponível. */
    suspend fun history(asset: Asset, range: QuoteRange): List<Long>?
}

/** Ativos que têm cotação em bolsa. */
val AssetKind.isQuotable: Boolean
    get() = this != AssetKind.TREASURY && this != AssetKind.FIXED_INCOME

/** O código não existe na fonte (diferente de falta de internet). */
private class NotFoundException(message: String) : IOException(message)

/**
 * Usa os endpoints públicos do Yahoo Finance (sem chave): `v8/finance/chart`
 * para o preço e `v1/finance/search` para a busca. Papéis da B3 ganham o
 * sufixo `.SA`; cripto é cotada direto em reais (`BTC-BRL`); o que vier em
 * outra moeda é convertido pelo câmbio do momento (`USDBRL=X`).
 *
 * Se o Yahoo falhar e o usuário tiver cadastrado um token da brapi.dev
 * (Mais › Cotações), papéis da B3 são buscados lá como reserva.
 */
@Singleton
internal class YahooQuoteRepository @Inject constructor(
    @ApplicationContext context: Context,
    private val investments: InvestmentRepository,
    private val settings: SettingsRepository,
) : QuoteRepository {

    private val json = Json { ignoreUnknownKeys = true }
    private val cache = mutableMapOf<String, Quote>()
    private val cacheLock = Mutex()
    private val fxCache = mutableMapOf<String, Pair<Double, Long>>()

    // Cotações da carteira, persistidas para a tela abrir já com a variação do dia.
    @Serializable
    private data class Stored(val lastRefreshMillis: Long? = null, val quotes: Map<Long, LiveQuote> = emptyMap())

    private val file = File(context.filesDir, "quotes-cache.json")
    private val stored = MutableStateFlow(Stored())
    private val loadLock = Mutex()
    private var loaded = false
    private val refreshLock = Mutex()
    private val _status = MutableStateFlow(QuoteStatus())

    override val liveQuotes: Flow<Map<Long, LiveQuote>> = stored.map { it.quotes }
    override val status: StateFlow<QuoteStatus> = _status.asStateFlow()

    init {
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch { ensureLoaded() }
    }

    private suspend fun ensureLoaded() = loadLock.withLock {
        if (loaded) return@withLock
        val s = withContext(Dispatchers.IO) {
            runCatching { if (file.exists()) json.decodeFromString(Stored.serializer(), file.readText()) else null }.getOrNull()
        }
        if (s != null) {
            stored.value = s
            _status.update { it.copy(lastRefreshMillis = s.lastRefreshMillis) }
        }
        loaded = true
    }

    private suspend fun persist(s: Stored) = withContext(Dispatchers.IO) {
        runCatching {
            val tmp = File(file.parentFile, file.name + ".tmp")
            tmp.writeText(json.encodeToString(Stored.serializer(), s))
            tmp.renameTo(file)
        }
    }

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
        val market = try {
            yahooChart(symbol, null) ?: throw NotFoundException("Ativo $ticker não encontrado")
        } catch (e: IOException) {
            brapiFallback(ticker, kind) ?: throw e
        }
        val rate = fxToBrl(market.currency)
        val prev = market.previousClose
        val quote = Quote(
            ticker = ticker.trim().uppercase(),
            name = market.name ?: ticker.uppercase(),
            priceCents = cents(market.price * rate),
            changePct = prev?.takeIf { it > 0 }?.let { (market.price - it) / it },
            currency = market.currency.uppercase(),
            fetchedAtMillis = System.currentTimeMillis(),
            previousCloseCents = prev?.let { cents(it * rate) },
            symbol = market.symbol.ifBlank { symbol },
            source = market.source,
        )
        cacheLock.withLock { cache[symbol] = quote }
        quote
    }

    private suspend fun brapiFallback(ticker: String, kind: AssetKind): MarketQuote? {
        val token = settings.settings.first().brapiToken?.takeIf { it.isNotBlank() } ?: return null
        val code = brapiSymbol(ticker, kind) ?: return null
        val body = runCatching { get("$BRAPI_HOST/api/quote/${enc(code)}", mapOf("Authorization" to "Bearer $token")) }.getOrNull()
        return body?.let { QuoteParsing.brapiQuote(it) }?.copy(symbol = code)
    }

    override suspend fun refreshPortfolio(): QuoteRefresh {
        ensureLoaded()
        refreshLock.withLock { return doRefresh() }
    }

    override suspend fun refresh(force: Boolean) {
        ensureLoaded()
        if (refreshLock.isLocked) return // já tem uma busca em andamento
        refreshLock.withLock {
            val assets = investments.assets.first().filter { it.kind.isQuotable }
            val last = stored.value.lastRefreshMillis
            val fresh = last != null && System.currentTimeMillis() - last < STALE_MILLIS && !_status.value.offline
            val missing = assets.any { it.id !in stored.value.quotes && it.id !in _status.value.failedAssetIds }
            if (force || !fresh || missing) doRefresh()
        }
    }

    private suspend fun doRefresh(): QuoteRefresh {
        val assets = investments.assets.first().filter { it.kind.isQuotable }
        if (assets.isEmpty()) return QuoteRefresh(0, emptyList())
        _status.update { it.copy(refreshing = true) }
        try {
            val now = System.currentTimeMillis()
            // A carteira inteira precisa de preço novo: ignora o cache de 1 minuto.
            cacheLock.withLock { cache.clear() }
            val gate = Semaphore(4)
            var networkFailures = 0
            val results = coroutineScope {
                assets.map { asset ->
                    async { gate.withPermit { asset to quote(asset.ticker, asset.kind) } }
                }.awaitAll()
            }
            val today = todayEpochDay()
            val quotes = stored.value.quotes.toMutableMap()
            val failed = mutableListOf<Asset>()
            for ((asset, result) in results) {
                val q = result.getOrNull()
                if (q == null) {
                    failed += asset
                    if (result.exceptionOrNull() !is NotFoundException) networkFailures++
                    continue
                }
                quotes[asset.id] = LiveQuote(asset.id, q.symbol, q.priceCents, q.previousCloseCents, now, q.source, q.currency)
                if (q.priceCents != asset.currentPrice || asset.priceUpdatedEpochDay != today) {
                    investments.updatePrice(asset.id, q.priceCents, today)
                }
            }
            // Esquece ativos que saíram da carteira.
            val ids = investments.assets.first().map { it.id }.toSet()
            quotes.keys.retainAll(ids)

            val offline = networkFailures == assets.size
            val s = Stored(lastRefreshMillis = if (offline) stored.value.lastRefreshMillis else now, quotes = quotes)
            stored.value = s
            persist(s)
            _status.value = QuoteStatus(
                refreshing = false,
                lastRefreshMillis = s.lastRefreshMillis,
                failedAssetIds = failed.map { it.id }.toSet(),
                offline = offline,
            )
            return QuoteRefresh(assets.size - failed.size, failed.map { it.ticker })
        } finally {
            _status.update { it.copy(refreshing = false) }
        }
    }

    override suspend fun history(asset: Asset, range: QuoteRange): List<Long>? {
        if (!asset.kind.isQuotable) return null
        return runCatching {
            val market = yahooChart(yahooSymbol(asset.ticker, asset.kind), range) ?: return null
            val rate = fxToBrl(market.currency)
            market.history.map { cents(it * rate) }.takeIf { it.size >= 2 }
        }.getOrNull()
    }

    /** Câmbio para reais (cache de 10 minutos). Ações de Londres vêm em pence (GBp). */
    private suspend fun fxToBrl(currency: String): Double {
        if (currency == "GBp" || currency == "GBX") return fxToBrl("GBP") / 100
        val c = currency.uppercase()
        if (c == "BRL") return 1.0
        cacheLock.withLock { fxCache[c] }?.let { (rate, at) -> if (System.currentTimeMillis() - at < STALE_MILLIS) return rate }
        val rate = yahooChart("${c}BRL=X", null)?.price ?: throw IOException("Sem câmbio para $c")
        cacheLock.withLock { fxCache[c] = rate to System.currentTimeMillis() }
        return rate
    }

    /** Gráfico do Yahoo; null se o símbolo não existe. */
    private suspend fun yahooChart(symbol: String, range: QuoteRange?): MarketQuote? {
        val r = range?.yahooRange ?: "1d"
        val i = range?.yahooInterval ?: "1d"
        val path = "/v8/finance/chart/${enc(symbol)}?range=$r&interval=$i"
        val body = try {
            get(CHART_HOST + path)
        } catch (e: NotFoundException) {
            return null
        } catch (e: IOException) {
            try { get(CHART_HOST_FALLBACK + path) } catch (e: NotFoundException) { return null }
        }
        return QuoteParsing.yahooChart(body)
    }

    private suspend fun get(url: String, headers: Map<String, String> = emptyMap()): String = withContext(Dispatchers.IO) {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = TIMEOUT
            conn.readTimeout = TIMEOUT
            // Sem um User-Agent de navegador o Yahoo recusa a requisição.
            conn.setRequestProperty("User-Agent", USER_AGENT)
            conn.setRequestProperty("Accept", "application/json")
            headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
            val code = conn.responseCode
            if (code == 404) throw NotFoundException("Ativo não encontrado")
            if (code !in 200..299) throw IOException("Serviço de cotação indisponível ($code)")
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun cents(reais: Double): Long = (reais * 100).roundToLong()

    companion object {
        private const val CHART_HOST = "https://query1.finance.yahoo.com"
        private const val CHART_HOST_FALLBACK = "https://query2.finance.yahoo.com"
        private const val SEARCH_HOST = "https://query2.finance.yahoo.com"
        private const val USER_AGENT = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36"
        private const val TIMEOUT = 10_000
        private const val CACHE_MILLIS = 60_000L
        private const val STALE_MILLIS = 10 * 60_000L
        private const val BRAPI_HOST = "https://brapi.dev"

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
