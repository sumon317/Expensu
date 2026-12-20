package com.expensu.app.util

/**
 * Parses user-entered amount strings into a finite Double.
 *
 * Pure, side-effect-free (unit-testable). Does NOT enforce "> 0" — callers
 * own that rule. Returns null for anything unparseable, including empty
 * strings, "NaN", "Infinity" and scientific notation ("1e5").
 *
 * Accepted shapes (examples):
 *  "42"        -> 42.0
 *  " 12,5 "    -> 12.5        (decimal comma)
 *  "1,234"     -> 1234.0      (thousands comma)
 *  "1,00,000"  -> 100000.0    (Indian thousands grouping)
 *  "1,234.56"  -> 1234.56     (both separators: dot is decimal)
 *  "1.234,56"  -> 1234.56     (both separators: comma is decimal)
 *  "12\u00A05" -> 125.0       (NBSP/space thousands stripped)
 */
object MoneyParser {

    /** ASCII whitespace + NBSP + figure space + narrow NBSP. */
    private val spacesRegex = Regex("[\\s\\u00A0\\u2007\\u202F]+")

    /**
     * Clearly-thousands comma groups: western "1,234,567" or Indian
     * "12,34,567" / "1,00,000" (the app's default currency is INR).
     * Everything else with a comma is treated as a decimal comma ("12,5").
     */
    private val thousandsCommaRegex =
        Regex("""^[+-]?\d{1,3}(,\d{3})+$|^[+-]?\d{1,2}(,\d{2})*,\d{3}$""")

    fun parse(input: String): Double? {
        // Trim + strip ALL spaces, incl. NBSP used by some keyboards/locales.
        var s = input.replace(spacesRegex, "")
        if (s.isEmpty()) return null

        // Money is never scientific notation; also blocks "1e5"-style entries.
        if (s.contains('e') || s.contains('E')) return null

        val hasDot = s.contains('.')
        val hasComma = s.contains(',')
        s = when {
            hasDot && hasComma ->
                // Both present: the LAST separator wins as the decimal point.
                if (s.lastIndexOf('.') > s.lastIndexOf(',')) {
                    s.replace(",", "")               // "1,234.56" -> "1234.56"
                } else {
                    s.replace(".", "").replace(',', '.') // "1.234,56" -> "1234.56"
                }
            hasComma ->
                if (thousandsCommaRegex.matches(s)) {
                    s.replace(",", "")               // "1,234" / "12,34,567" -> "1234" / "1234567"
                } else {
                    s.replace(',', '.')              // "12,5" -> "12.5"
                }
            else -> s
        }
        if (s.isEmpty()) return null

        // toDoubleOrNull accepts "NaN"/"Infinity"; takeIf(isFinite) rejects them,
        // and the cap keeps aggregates from overflowing to Infinity.
        return s.toDoubleOrNull()?.takeIf { it.isFinite() && it <= 1e15 }
    }
}
