package com.expensu.app.util

import java.text.NumberFormat
import java.util.Currency
import java.util.Locale
import kotlin.math.abs

/**
 * Multi-currency formatter supporting Indian lakh grouping for INR, zero-decimal JPY,
 * compact chart labels, and safe fallback for unknown ISO codes.
 */
object CurrencyFormatter {

    data class CurrencyOption(val code: String, val symbol: String, val name: String)

    val supportedCurrencies: List<CurrencyOption> = listOf(
        CurrencyOption("INR", "₹", "Indian Rupee"),
        CurrencyOption("USD", "$", "US Dollar"),
        CurrencyOption("EUR", "€", "Euro"),
        CurrencyOption("GBP", "£", "British Pound"),
        CurrencyOption("JPY", "¥", "Japanese Yen"),
        CurrencyOption("CAD", "CA$", "Canadian Dollar"),
        CurrencyOption("AUD", "A$", "Australian Dollar"),
        CurrencyOption("BDT", "৳", "Bangladeshi Taka"),
        CurrencyOption("SGD", "S$", "Singapore Dollar"),
        CurrencyOption("AED", "د.إ", "UAE Dirham"),
        CurrencyOption("CHF", "CHF", "Swiss Franc")
    )

    private val localeMap = mapOf(
        "INR" to Locale.Builder().setLanguage("en").setRegion("IN").build(),
        "USD" to Locale.US,
        "EUR" to Locale.GERMANY,
        "GBP" to Locale.UK,
        "JPY" to Locale.JAPAN,
        "CAD" to Locale.CANADA,
        "AUD" to Locale.Builder().setLanguage("en").setRegion("AU").build(),
        "BDT" to Locale.Builder().setLanguage("en").setRegion("BD").build(),
        "SGD" to Locale.Builder().setLanguage("en").setRegion("SG").build(),
        "AED" to Locale.Builder().setLanguage("en").setRegion("AE").build(),
        "CHF" to Locale.Builder().setLanguage("de").setRegion("CH").build()
    )

    fun symbolFor(currencyCode: String): String {
        val upper = currencyCode.uppercase(Locale.US)
        supportedCurrencies.firstOrNull { it.code == upper }?.let { return it.symbol }
        return runCatching { Currency.getInstance(upper).symbol }.getOrDefault(upper)
    }

    fun format(amount: Double, currencyCode: String = "INR"): String {
        val code = currencyCode.uppercase(Locale.US).ifBlank { "INR" }
        val safe = if (amount.isFinite()) amount else 0.0
        val sign = if (safe < 0.0) "-" else ""
        val absVal = abs(safe)
        val locale = localeMap[code]
        return if (locale != null) {
            val nf = NumberFormat.getCurrencyInstance(locale)
            runCatching {
                nf.currency = Currency.getInstance(code)
            }
            if (code == "JPY") {
                nf.maximumFractionDigits = 0
                nf.minimumFractionDigits = 0
            } else {
                val hasDecimals = kotlin.math.abs(absVal - kotlin.math.round(absVal)) > 0.004
                nf.maximumFractionDigits = if (hasDecimals) 2 else 0
                nf.minimumFractionDigits = if (hasDecimals) 2 else 0
            }
            "$sign${nf.format(absVal)}"
        } else {
            val known = runCatching { Currency.getInstance(code) }.getOrNull()
            if (known != null) {
                val nf = NumberFormat.getCurrencyInstance(Locale.US)
                nf.currency = known
                "$sign${nf.format(absVal)}"
            } else {
                "$sign$code ${String.format(Locale.US, "%.2f", absVal)}"
            }
        }
    }

    fun formatCompact(amount: Double, currencyCode: String = "INR"): String {
        val symbol = symbolFor(currencyCode)
        val sign = if (amount < 0) "-" else ""
        val absVal = abs(amount)
        return when {
            absVal >= 1_000_000 -> "$sign$symbol${String.format(Locale.US, "%.1fM", absVal / 1_000_000)}"
            absVal >= 1_000 -> "$sign$symbol${String.format(Locale.US, "%.1fk", absVal / 1_000)}"
            else -> format(amount, currencyCode)
        }
    }
}
