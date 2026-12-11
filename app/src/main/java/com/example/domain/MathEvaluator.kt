package com.example.domain

import kotlin.math.pow
import kotlin.math.sqrt

object MathEvaluator {

    fun tryEvaluateSpokenOrText(input: String): Double? {
        val normalized = normalizeMathExpression(input) ?: return null
        return try {
            val result = Parser(normalized).parse()
            if (result.isNaN() || result.isInfinite()) null else result
        } catch (_: Throwable) {
            null
        }
    }

    fun formatResult(value: Double): String {
        val longVal = value.toLong()
        return if (value == longVal.toDouble()) {
            longVal.toString()
        } else {
            String.format(java.util.Locale.US, "%.4f", value).trimEnd('0').trimEnd('.')
        }
    }

    internal fun normalizeMathExpression(raw: String): String? {
        var s = raw.lowercase()
            .replace("×", "*")
            .replace("x", "*")
            .replace("÷", "/")
            .replace("multiplied by", "*")
            .replace("times", "*")
            .replace("into", "*")
            .replace("गुणा", "*")
            .replace("divided by", "/")
            .replace("divide by", "/")
            .replace("भाग", "/")
            .replace("plus", "+")
            .replace("add", "+")
            .replace("जोड", "+")
            .replace("minus", "-")
            .replace("subtract", "-")
            .replace("घटाउ", "-")
            .replace("percent of", "*0.01*")
            .replace("modulo", "%")
            .replace("mod", "%")
            .replace("power", "^")

        // Handle "square root of N"
        val sqrtRegex = Regex("""square root of\s+([0-9]+(?:\.[0-9]+)?)""")
        s = sqrtRegex.replace(s) { match ->
            val v = match.groupValues[1].toDoubleOrNull() ?: 0.0
            sqrt(v).toString()
        }

        // Extract expression characters
        val filtered = buildString {
            for (c in s) {
                if (c.isDigit() || c in charArrayOf('.', '+', '-', '*', '/', '%', '^', '(', ')')) {
                    append(c)
                }
            }
        }

        // Require at least one operator and two digits so random numbers aren't treated as calculations
        val hasOperator = filtered.any { it in charArrayOf('+', '-', '*', '/', '%', '^') }
        val digitCount = filtered.count { it.isDigit() }
        return if (hasOperator && digitCount >= 2) filtered else null
    }

    private class Parser(private val expr: String) {
        private var pos = -1
        private var ch = 0

        private fun nextChar() {
            pos++
            ch = if (pos < expr.length) expr[pos].code else -1
        }

        private fun eat(charToEat: Int): Boolean {
            while (ch == ' '.code) nextChar()
            if (ch == charToEat) {
                nextChar()
                return true
            }
            return false
        }

        fun parse(): Double {
            nextChar()
            val x = parseExpression()
            if (pos < expr.length) throw IllegalArgumentException("Unexpected char: ${ch.toChar()}")
            return x
        }

        private fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                x = when {
                    eat('+'.code) -> x + parseTerm()
                    eat('-'.code) -> x - parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parsePower()
            while (true) {
                x = when {
                    eat('*'.code) -> x * parsePower()
                    eat('/'.code) -> {
                        val divisor = parsePower()
                        if (divisor == 0.0) throw ArithmeticException("Division by zero")
                        x / divisor
                    }
                    eat('%'.code) -> x % parsePower()
                    else -> return x
                }
            }
        }

        private fun parsePower(): Double {
            var x = parseFactor()
            if (eat('^'.code)) {
                x = x.pow(parsePower())
            }
            return x
        }

        private fun parseFactor(): Double {
            if (eat('+'.code)) return parseFactor()
            if (eat('-'.code)) return -parseFactor()
            val startPos = pos
            val x: Double
            if (eat('('.code)) {
                x = parseExpression()
                if (!eat(')'.code)) throw IllegalArgumentException("Missing closing parenthesis")
            } else if ((ch in '0'.code..'9'.code) || ch == '.'.code) {
                while ((ch in '0'.code..'9'.code) || ch == '.'.code) nextChar()
                x = expr.substring(startPos, pos).toDouble()
            } else {
                throw IllegalArgumentException("Unexpected: ${ch.toChar()}")
            }
            return x
        }
    }
}
