package com.example.util

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.abs

/**
 * Safe pure-Kotlin Shunting-yard expression evaluator for Calculator tool.
 * Supports +, -, *, /, %, parentheses, decimals, unary minus.
 */
object MathEvaluator {

    fun evaluate(rawInput: String): Result<String> {
        val cleaned = rawInput
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace(",", "")
            .replace("\\s+".toRegex(), "")
        if (cleaned.isEmpty()) return Result.success("")
        return runCatching {
            val tokens = tokenize(cleaned)
            val rpn = toRpn(tokens)
            val value = evalRpn(rpn)
            formatNumber(value)
        }
    }

    private fun tokenize(expr: String): List<String> {
        val tokens = mutableListOf<String>()
        var i = 0
        while (i < expr.length) {
            val c = expr[i]
            when {
                c.isDigit() || c == '.' -> {
                    val sb = StringBuilder()
                    var dotSeen = false
                    while (i < expr.length && (expr[i].isDigit() || expr[i] == '.')) {
                        if (expr[i] == '.') {
                            if (dotSeen) throw IllegalArgumentException("Invalid decimal")
                            dotSeen = true
                        }
                        sb.append(expr[i])
                        i++
                    }
                    tokens.add(sb.toString())
                    // Handle implicit multiplication before '(' e.g. 2(3)
                    if (i < expr.length && expr[i] == '(') tokens.add("*")
                }
                c == '(' -> {
                    tokens.add("(")
                    i++
                }
                c == ')' -> {
                    tokens.add(")")
                    i++
                    if (i < expr.length && (expr[i].isDigit() || expr[i] == '(')) tokens.add("*")
                }
                c == '%' -> {
                    tokens.add("%")
                    i++
                }
                c in listOf('+', '-', '*', '/') -> {
                    val prev = tokens.lastOrNull()
                    val isUnaryMinus = c == '-' && (prev == null || prev in listOf("+", "-", "*", "/", "("))
                    if (isUnaryMinus) {
                        tokens.add("0")
                        tokens.add("-")
                    } else if (c == '+' && (prev == null || prev in listOf("+", "-", "*", "/", "("))) {
                        // ignore unary +
                    } else {
                        tokens.add(c.toString())
                    }
                    i++
                }
                else -> throw IllegalArgumentException("Invalid character: $c")
            }
        }
        return tokens
    }

    private fun precedence(op: String): Int = when (op) {
        "+", "-" -> 1
        "*", "/" -> 2
        "%" -> 3
        else -> 0
    }

    private fun toRpn(tokens: List<String>): List<String> {
        val output = mutableListOf<String>()
        val stack = ArrayDeque<String>()
        for (t in tokens) {
            when {
                t.toDoubleOrNull() != null -> output.add(t)
                t == "(" -> stack.addLast(t)
                t == ")" -> {
                    while (stack.isNotEmpty() && stack.last() != "(") {
                        output.add(stack.removeLast())
                    }
                    if (stack.isEmpty()) throw IllegalArgumentException("Mismatched parentheses")
                    stack.removeLast()
                }
                t == "%" -> {
                    output.add("100")
                    output.add("/")
                }
                else -> {
                    while (stack.isNotEmpty() && precedence(stack.last()) >= precedence(t)) {
                        output.add(stack.removeLast())
                    }
                    stack.addLast(t)
                }
            }
        }
        while (stack.isNotEmpty()) {
            val top = stack.removeLast()
            if (top == "(" || top == ")") throw IllegalArgumentException("Mismatched parentheses")
            output.add(top)
        }
        return output
    }

    private fun evalRpn(rpn: List<String>): BigDecimal {
        val stack = ArrayDeque<BigDecimal>()
        for (t in rpn) {
            val num = t.toBigDecimalOrNull()
            if (num != null) {
                stack.addLast(num)
            } else {
                if (stack.size < 2) throw IllegalArgumentException("Incomplete expression")
                val b = stack.removeLast()
                val a = stack.removeLast()
                val res = when (t) {
                    "+" -> a.add(b, MathContext.DECIMAL128)
                    "-" -> a.subtract(b, MathContext.DECIMAL128)
                    "*" -> a.multiply(b, MathContext.DECIMAL128)
                    "/" -> {
                        if (b.compareTo(BigDecimal.ZERO) == 0) throw ArithmeticException("Cannot divide by 0")
                        a.divide(b, 12, RoundingMode.HALF_UP)
                    }
                    else -> throw IllegalArgumentException("Unknown operator: $t")
                }
                stack.addLast(res)
            }
        }
        if (stack.size != 1) throw IllegalArgumentException("Invalid expression")
        return stack.last()
    }

    private fun formatNumber(value: BigDecimal): String {
        val stripped = value.stripTrailingZeros()
        val absVal = stripped.abs()
        return if (absVal >= BigDecimal("1E12") || (absVal > BigDecimal.ZERO && absVal < BigDecimal("1E-7"))) {
            String.format("%.6E", stripped.toDouble())
        } else {
            stripped.toPlainString()
        }
    }

    fun isNearZero(value: Double): Boolean = abs(value) < 1e-12
}
