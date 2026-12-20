package com.expensu.app.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** A pickable search result for the holding editor. */
data class HoldingSuggestion(
    val name: String,
    val ticker: String,
    val assetType: String,
    val source: String
)

/** One row of AMFI's official NAV feed: scheme name, NAV and the NAV date. */
data class AmfiNavEntry(val schemeName: String, val nav: Double, val date: String)

/** Live quote for a ticker: last price and the previous close (for today's move). */
data class YahooQuote(val price: Double, val previousClose: Double?) {
    val changePct: Double? get() = previousClose?.takeIf { it > 0.0 }?.let { ((price - it) / it) * 100.0 }
}

/**
 * Parsing for free market-data feeds. Kept pure so they are unit-testable offline.
 * Sources: AMFI's official NAV file (mutual funds) and Yahoo Finance chart quotes (NSE/BSE symbols).
 */
object MarketDataParsers {

    private const val AMFI_COLUMNS = 8

    fun parseAmfiNav(text: String): List<AmfiNavEntry> =
        text.lineSequence().mapNotNull { line ->
            val parts = line.split(";")
            if (parts.size < AMFI_COLUMNS) return@mapNotNull null
            val nav = parts[6].trim().toDoubleOrNull()?.takeIf { it > 0.0 } ?: return@mapNotNull null
            val name = "${parts[3].trim()} ${parts[4].trim()} ${parts[5].trim()}".trim()
            if (name.isBlank()) return@mapNotNull null
            AmfiNavEntry(schemeName = name, nav = nav, date = parts[7].trim())
        }.toList()

    fun parseYahooPrice(json: String): Double? = parseYahooQuote(json)?.price

    /** Yahoo search results as holding suggestions, Indian listings first. */
    fun parseYahooSearch(json: String, limit: Int = 8): List<HoldingSuggestion> = runCatching {
        val quotes = JSONObject(json).getJSONArray("quotes")
        (0 until quotes.length()).mapNotNull { i ->
            val q = quotes.getJSONObject(i)
            val symbol = q.optString("symbol").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val type = q.optString("quoteType")
            when (type) {
                "EQUITY", "ETF" -> HoldingSuggestion(
                    name = q.optString("shortname").ifBlank { q.optString("longname") }.ifBlank { symbol },
                    ticker = symbol,
                    assetType = if (type == "ETF") "Stocks/ETF" else "Stocks/ETF",
                    source = "Yahoo"
                )
                "MUTUALFUND" -> HoldingSuggestion(
                    name = q.optString("shortname").ifBlank { q.optString("longname") }.ifBlank { symbol },
                    ticker = symbol,
                    assetType = "Mutual Fund",
                    source = "Yahoo"
                )
                else -> null
            }
        }.sortedBy { if (it.ticker.endsWith(".NS") || it.ticker.endsWith(".BO")) 0 else 1 }
            .take(limit)
    }.getOrElse { emptyList() }

    /** Historical daily closes as (epochSeconds, close) pairs; empty when unavailable. */
    fun parseYahooHistory(json: String): List<Pair<Long, Double>> = runCatching {
        val result = JSONObject(json).getJSONObject("chart")
            .getJSONArray("result").getJSONObject(0)
        val stamps = result.getJSONArray("timestamp")
        val closes = result.getJSONObject("indicators").getJSONArray("quote")
            .getJSONObject(0).getJSONArray("close")
        (0 until minOf(stamps.length(), closes.length())).mapNotNull { i ->
            val close = closes.optDouble(i, Double.NaN)
            if (close.isNaN()) null else stamps.getLong(i) to close
        }
    }.getOrElse { emptyList() }

    /** AMFI schemes whose name contains the query, deduplicated by scheme base name. */
    fun searchAmfi(query: String, entries: List<AmfiNavEntry>, limit: Int = 8): List<HoldingSuggestion> {
        val q = query.trim().lowercase()
        if (q.length < 2) return emptyList()
        return entries.asSequence()
            .filter { it.schemeName.lowercase().contains(q) }
            .distinctBy { it.schemeName.substringBefore(" Direct").substringBefore(" Regular").trim() }
            .take(limit)
            .map {
                HoldingSuggestion(
                    name = it.schemeName,
                    ticker = "",
                    assetType = "Mutual Fund",
                    source = "AMFI"
                )
            }
            .toList()
    }

    /** Price plus previous close, from the chart meta block. */
    fun parseYahooQuote(json: String): YahooQuote? = runCatching {
        val result = JSONObject(json).getJSONObject("chart")
            .getJSONArray("result").getJSONObject(0)
        val meta = result.getJSONObject("meta")
        // regularMarketPrice can be stale for illiquid ETFs; the last traded close
        // in the series is more trustworthy when both are available.
        val closes = result.optJSONObject("indicators")
            ?.optJSONArray("quote")?.optJSONObject(0)?.optJSONArray("close")
        val lastClose = closes?.let { arr ->
            (arr.length() - 1 downTo 0).firstNotNullOfOrNull { i ->
                arr.optDouble(i, Double.NaN).takeUnless { it.isNaN() }
            }
        }
        val price = (lastClose ?: meta.getDouble("regularMarketPrice")).takeIf { it > 0.0 } ?: return null
        val prev = if (meta.has("chartPreviousClose")) meta.getDouble("chartPreviousClose") else meta.optDouble("previousClose", 0.0)
        YahooQuote(price = price, previousClose = prev.takeIf { it > 0.0 })
    }.getOrNull()

    /** Token-overlap matcher: best AMFI scheme for a short user-typed fund name. */
    fun bestAmfiMatch(query: String, entries: List<AmfiNavEntry>): AmfiNavEntry? {
        fun tokens(s: String): Set<String> =
            s.lowercase()
                .replace(Regex("[^a-z0-9 ]"), " ")
                .split(" ")
                .filter { it.length > 2 && it !in STOP_WORDS }
                .toSet()
        val q = tokens(query)
        if (q.isEmpty()) return null
        return entries
            .map { e ->
                val eTokens = tokens(e.schemeName)
                val overlap = q.intersect(eTokens).size.toDouble() / q.size
                e to overlap
            }
            .filter { (_, score) -> score >= 0.6 }
            .maxByOrNull { (_, score) -> score }
            ?.first
    }

    private val STOP_WORDS = setOf("fund", "plan", "option", "growth", "scheme", "direct", "regular")
}

/** Minimal HTTP client for the free quote feeds. */
class MarketDataClient {

    suspend fun fetchAmfiNavs(): List<AmfiNavEntry> = withContext(Dispatchers.IO) {
        MarketDataParsers.parseAmfiNav(get(AMFI_URL))
    }

    /** Symbol like "RELIANCE.NS" (NSE) or "500325.BO" (BSE). */
    suspend fun fetchYahooQuote(symbol: String): YahooQuote? = withContext(Dispatchers.IO) {
        val clean = symbol.trim().uppercase()
        if (clean.isEmpty()) return@withContext null
        MarketDataParsers.parseYahooQuote(get("$YAHOO_URL/$clean?interval=5m&range=1d"))
    }

    suspend fun fetchYahooPrice(symbol: String): Double? = fetchYahooQuote(symbol)?.price

    /** Historical closes for the holding chart; range/interval follow Yahoo's API (e.g. 1d/5m, 5y/1wk). */
    suspend fun fetchYahooHistory(
        symbol: String,
        range: String = "1y",
        interval: String = "1d"
    ): List<Pair<Long, Double>> = withContext(Dispatchers.IO) {
        val clean = symbol.trim().uppercase()
        if (clean.isEmpty()) return@withContext emptyList()
        MarketDataParsers.parseYahooHistory(get("$YAHOO_URL/$clean?interval=$interval&range=$range"))
    }

    /** Free-text search across stocks/ETFs (Yahoo) and mutual funds (AMFI). */
    suspend fun searchHoldings(query: String, amfi: List<AmfiNavEntry>): List<HoldingSuggestion> =
        withContext(Dispatchers.IO) {
            val stocks = runCatching {
                MarketDataParsers.parseYahooSearch(
                    get("https://query1.finance.yahoo.com/v1/finance/search?q=${java.net.URLEncoder.encode(query, "UTF-8")}&quotesCount=15&newsCount=0")
                )
            }.getOrElse { emptyList() }
            stocks + MarketDataParsers.searchAmfi(query, amfi)
        }

    private fun get(url: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        return try {
            conn.connectTimeout = 15_000
            conn.readTimeout = 20_000
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Android) Expensu")
            conn.setRequestProperty("Accept-Encoding", "identity")
            if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode} for $url")
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private companion object {
        const val AMFI_URL = "https://portal.amfiindia.com/spages/NAVAll.txt"
        const val YAHOO_URL = "https://query1.finance.yahoo.com/v8/finance/chart"
    }
}
