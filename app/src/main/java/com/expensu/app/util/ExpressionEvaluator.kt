package com.expensu.app.util

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Pure recursive-descent math expression evaluator for the calculator numpad.
 *
 * Supports +, -, *, /, ×, ÷, %, parentheses, unary +/-, and decimal numbers.
 * Percentage semantics:
 *  - "100 + 18%" -> 118.0 (adds 18% of left operand)
 *  - "100 - 10%" -> 90.0  (subtracts 10% of left operand)
 *  - "200 * 15%" -> 30.0  (15% of 200)
 *  - "50%"       -> 0.5
 */
object ExpressionEvaluator {

    fun evaluate(raw: String): Double? {
        val cleaned = raw
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace(",", "")
            .replace(Regex("\\s+"), "")
        if (cleaned.isEmpty()) return null
        // Single plain number fast-path
        cleaned.toDoubleOrNull()?.let { num ->
            return num.takeIf { it.isFinite() }
        }
        val parser = Parser(cleaned)
        val result = parser.parseExpression() ?: return null
        if (!parser.isAtEnd()) return null
        if (!result.isFinite()) return null
        return BigDecimal.valueOf(result).setScale(2, RoundingMode.HALF_UP).toDouble()
    }

    fun formatResult(value: Double): String {
        val rounded = BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros()
        return if (rounded.scale() <= 0) {
            rounded.toLong().toString()
        } else {
            rounded.toPlainString()
        }
    }

    private class Parser(private val input: String) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= input.length

        fun parseExpression(): Double? {
            var left = parseTerm() ?: return null
            while (pos < input.length) {
                val op = input[pos]
                if (op != '+' && op != '-') break
                pos++
                val isPct = hasTrailingPercentForNextFactor()
                val right = parseTerm() ?: return null
                left = if (isPct) {
                    val delta = left * right
                    if (op == '+') left + delta else left - delta
                } else {
                    if (op == '+') left + right else left - right
                }
            }
            return left
        }

        private fun hasTrailingPercentForNextFactor(): Boolean {
            // Look ahead for simple "<number>%" without chaining another * or /
            var p = pos
            if (p < input.length && (input[p] == '+' || input[p] == '-')) p++
            var sawDigit = false
            while (p < input.length && (input[p].isDigit() || input[p] == '.')) {
                sawDigit = true
                p++
            }
            return sawDigit && p < input.length && input[p] == '%' &&
                (p + 1 >= input.length || input[p + 1] == '+' || input[p + 1] == '-' || input[p + 1] == ')')
        }

        private fun parseTerm(): Double? {
            var left = parseUnary() ?: return null
            while (pos < input.length) {
                val op = input[pos]
                if (op != '*' && op != '/') break
                pos++
                val right = parseUnary() ?: return null
                if (op == '/') {
                    if (right == 0.0) return null
                    left /= right
                } else {
                    left *= right
                }
            }
            return left
        }

        private fun parseUnary(): Double? {
            if (pos < input.length) {
                if (input[pos] == '+') {
                    pos++
                    return parseUnary()
                }
                if (input[pos] == '-') {
                    pos++
                    val value = parseUnary() ?: return null
                    return -value
                }
            }
            return parsePostfix()
        }

        private fun parsePostfix(): Double? {
            var value = parsePrimary() ?: return null
            while (pos < input.length && input[pos] == '%') {
                pos++
                value /= 100.0
            }
            return value
        }

        private fun parsePrimary(): Double? {
            if (pos >= input.length) return null
            if (input[pos] == '(') {
                pos++
                val inner = parseExpression() ?: return null
                if (pos >= input.length || input[pos] != ')') return null
                pos++
                return inner
            }
            val start = pos
            var dotCount = 0
            while (pos < input.length && (input[pos].isDigit() || input[pos] == '.')) {
                if (input[pos] == '.') dotCount++
                if (dotCount > 1) return null
                pos++
            }
            if (pos == start) return null
            val token = input.substring(start, pos)
            if (token == ".") return null
            return token.toDoubleOrNull()
        }
    }
}
