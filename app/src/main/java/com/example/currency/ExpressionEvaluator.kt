package com.example.currency

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

object ExpressionEvaluator {

    /**
     * Safely evaluates simple arithmetic expressions typed into the amount field,
     * such as "100", "250+45.5", "120*3", "500/4", or "(10+20)*2".
     * Returns null if input is empty or invalid.
     */
    fun evaluate(rawInput: String): Double? {
        val cleaned = rawInput
            .replace(",", "")
            .replace(" ", "")
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
        if (cleaned.isEmpty()) return null
        val parser = Parser(cleaned)
        return try {
            val value = parser.parseExpression()
            if (!parser.isAtEnd() || value.isNaN() || value.isInfinite()) null else value
        } catch (_: Exception) {
            null
        }
    }

    fun hasOperator(rawInput: String): Boolean {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return false
        val start = if (trimmed.startsWith("-") || trimmed.startsWith("+")) 1 else 0
        for (i in start until trimmed.length) {
            when (trimmed[i]) {
                '+', '-', '*', '/', '×', '÷', '−' -> return true
            }
        }
        return false
    }

    private class Parser(private val text: String) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= text.length

        private fun peek(): Char? = if (pos < text.length) text[pos] else null

        private fun consume(): Char = text[pos++]

        fun parseExpression(): Double {
            var left = parseTerm()
            while (peek() == '+' || peek() == '-') {
                val op = consume()
                val right = parseTerm()
                left = if (op == '+') left + right else left - right
            }
            return left
        }

        private fun parseTerm(): Double {
            var left = parseFactor()
            while (peek() == '*' || peek() == '/') {
                val op = consume()
                val right = parseFactor()
                if (op == '*') {
                    left *= right
                } else {
                    if (right == 0.0) throw ArithmeticException("Divide by zero")
                    left /= right
                }
            }
            return left
        }

        private fun parseFactor(): Double {
            val ch = peek() ?: throw IllegalArgumentException("Unexpected end")
            return when {
                ch == '+' -> {
                    consume()
                    parseFactor()
                }
                ch == '-' -> {
                    consume()
                    -parseFactor()
                }
                ch == '(' -> {
                    consume()
                    val value = parseExpression()
                    if (peek() != ')') throw IllegalArgumentException("Missing closing paren")
                    consume()
                    value
                }
                ch.isDigit() || ch == '.' -> parseNumber()
                else -> throw IllegalArgumentException("Unexpected char: $ch")
            }
        }

        private fun parseNumber(): Double {
            val start = pos
            var seenDot = false
            while (!isAtEnd()) {
                val c = text[pos]
                if (c.isDigit()) {
                    pos++
                } else if (c == '.' && !seenDot) {
                    seenDot = true
                    pos++
                } else {
                    break
                }
            }
            val token = text.substring(start, pos)
            if (token == "." || token.isEmpty()) throw IllegalArgumentException("Invalid number")
            return token.toDouble()
        }
    }
}

object CurrencyFormatter {
    private val usSymbols = DecimalFormatSymbols(Locale.US)

    fun formatAmount(value: Double, decimalsOverride: Int? = null): String {
        if (value.isNaN() || value.isInfinite()) return "0.00"
        val absVal = abs(value)
        val pattern = when {
            decimalsOverride != null -> {
                if (decimalsOverride <= 0) "#,##0"
                else "#,##0." + "0".repeat(decimalsOverride)
            }
            absVal == 0.0 -> "#,##0.00"
            absVal >= 1000.0 -> "#,##0.00"
            absVal >= 1.0 -> "#,##0.00"
            absVal >= 0.01 -> "#,##0.0000"
            else -> "#,##0.000000"
        }
        return DecimalFormat(pattern, usSymbols).format(value)
    }

    fun formatRate(rate: Double): String {
        if (rate.isNaN() || rate.isInfinite()) return "—"
        val absRate = abs(rate)
        val pattern = when {
            absRate >= 1000.0 -> "#,##0.00"
            absRate >= 100.0 -> "#,##0.000"
            absRate >= 1.0 -> "#,##0.0000"
            absRate >= 0.01 -> "0.00000"
            else -> "0.000000"
        }
        return DecimalFormat(pattern, usSymbols).format(rate)
    }

    fun formatInputClean(value: Double): String {
        if (value == value.toLong().toDouble() && abs(value) < 1e12) {
            return value.toLong().toString()
        }
        return DecimalFormat("0.######", usSymbols).format(value)
    }
}
