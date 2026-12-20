package com.expensu.app.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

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

    /** Price plus previous close, from the chart meta block. */
    fun parseYahooQuote(json: String): YahooQuote? = runCatching {
        val meta = JSONObject(json).getJSONObject("chart")
            .getJSONArray("result").getJSONObject(0)
            .getJSONObject("meta")
        val price = meta.getDouble("regularMarketPrice").takeIf { it > 0.0 } ?: return null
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
        MarketDataParsers.parseYahooQuote(get("$YAHOO_URL/$clean?interval=1d&range=1d"))
    }

    suspend fun fetchYahooPrice(symbol: String): Double? = fetchYahooQuote(symbol)?.price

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
