package com.expensu.app.util

/**
 * Parses natural-language expense phrases from voice dictation or quick typing.
 * Example: "Spent 240 on coffee at Blue Tokai" -> amount=240.0, category="Coffee", place="Blue Tokai", note="coffee"
 */
object QuickExpenseParser {

    data class ParsedExpense(
        val amount: Double?,
        val category: String,
        val place: String,
        val note: String,
        val isIncome: Boolean = false
    )

    private val amountRegex = Regex("""[₹$€£¥৳]?\s*(\d+(?:[.,]\d{1,2})?)""")
    private val placeRegex = Regex("""\b(?:at|@|in|from)\s+([A-Za-z0-9 '&.\-]{2,32})""", RegexOption.IGNORE_CASE)
    private val fillerPrefix = Regex("""^(?:i\s+)?(?:spent|paid|bought|got|received|earned|for|on)\s+""", RegexOption.IGNORE_CASE)

    private val incomeKeywords = listOf("salary", "received", "earned", "refund", "cashback", "freelance", "dividend", "bonus", "income")

    private val categoryKeywords = listOf(
        "Coffee" to listOf("coffee", "cafe", "latte", "espresso", "tea", "chai", "starbucks", "tokai"),
        "Food" to listOf("food", "lunch", "dinner", "breakfast", "pizza", "burger", "meal", "snack", "restaurant", "biryani", "zomato", "swiggy"),
        "Groceries" to listOf("grocery", "groceries", "milk", "vegetables", "fruit", "supermarket", "mart", "bread"),
        "Transport" to listOf("uber", "ola", "taxi", "cab", "metro", "bus", "train", "fuel", "petrol", "diesel", "auto", "parking", "flight"),
        "Stay" to listOf("hotel", "hostel", "airbnb", "stay", "room", "rent"),
        "Bills" to listOf("bill", "electricity", "water", "internet", "wifi", "recharge", "mobile", "netflix", "spotify", "subscription"),
        "Shopping" to listOf("shirt", "shoes", "clothes", "amazon", "flipkart", "mall", "shop", "stationary", "stationery"),
        "Health" to listOf("pharmacy", "medicine", "doctor", "hospital", "gym", "clinic"),
        "Entertainment" to listOf("movie", "cinema", "game", "concert", "ticket", "party", "bar", "drinks"),
        "Salary" to listOf("salary", "paycheck", "payroll"),
        "Freelance" to listOf("freelance", "client", "invoice", "consulting")
    )

    fun parse(raw: String): ParsedExpense {
        val text = raw.trim()
        if (text.isEmpty()) {
            return ParsedExpense(amount = null, category = "General", place = "", note = "")
        }

        val amountMatch = amountRegex.find(text)
        val amount = amountMatch?.groupValues?.getOrNull(1)
            ?.replace(",", ".")
            ?.toDoubleOrNull()
            ?.takeIf { it.isFinite() && it > 0.0 }

        val placeMatch = placeRegex.find(text)
        val place = placeMatch?.groupValues?.getOrNull(1)?.trim().orEmpty()

        val lower = text.lowercase()
        val isIncome = incomeKeywords.any { lower.contains(it) }
        val category = categoryKeywords.firstOrNull { (_, keywords) ->
            keywords.any { lower.contains(it) }
        }?.first ?: if (isIncome) "Salary" else "General"

        var cleanedNote = text
        if (amountMatch != null) {
            cleanedNote = cleanedNote.removeRange(amountMatch.range)
        }
        if (placeMatch != null) {
            cleanedNote = cleanedNote.replace(placeMatch.value, "")
        }
        cleanedNote = cleanedNote
            .replace(Regex("""\b(?:euros?|dollars?|rupees?|inr|usd|eur|gbp)\b""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
        // Strip leading conversational verbs repeatedly (e.g. "I spent on ")
        repeat(2) {
            cleanedNote = cleanedNote.replace(fillerPrefix, "").trim()
        }
        cleanedNote = cleanedNote.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }

        return ParsedExpense(
            amount = amount,
            category = category,
            place = place,
            note = cleanedNote.ifBlank { if (place.isNotBlank()) place else category },
            isIncome = isIncome
        )
    }
}
