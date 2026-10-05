package com.expensu.app.util

import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

/** Formats amounts using the currencyCode stored in DataStore (default INR). */
object CurrencyFormatter {
    fun format(amount: Double, currencyCode: String): String {
        return try {
            val currency = Currency.getInstance(currencyCode.uppercase())
            // Use default locale but force currency; en-IN gives Rs grouping for INR.
            val locale = if (currencyCode.equals("INR", ignoreCase = true)) {
                Locale("en", "IN")
            } else {
                Locale.getDefault()
            }
            val nf = NumberFormat.getCurrencyInstance(locale)
            nf.currency = currency
            nf.format(amount)
        } catch (_: Exception) {
            "$currencyCode %.2f".format(amount)
        }
    }
}
