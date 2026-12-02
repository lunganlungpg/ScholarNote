package com.scholarnote.core.science.math

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cbrt
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.cosh
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.log2
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.math.tanh

sealed interface MathExpr {
    data class Num(val value: Double) : MathExpr
    data class Var(val name: String) : MathExpr
    data class Unary(val op: Char, val inner: MathExpr) : MathExpr
    data class Binary(val op: Char, val left: MathExpr, val right: MathExpr) : MathExpr
    data class Call(val name: String, val args: List<MathExpr>) : MathExpr
}

data class MathEvalResult(
    val value: Double,
    val formatted: String
)

/**
 * Offline recursive-descent scientific expression parser and numerical calculus evaluator.
 */
object MathExpressionEngine {

    private val defaultConstants: Map<String, Double> = mapOf(
        "pi" to PI,
        "π" to PI,
        "e" to kotlin.math.E,
        "tau" to 2.0 * PI,
        "phi" to (1.0 + sqrt(5.0)) / 2.0
    )

    private val knownFunctions: Set<String> = setOf(
        "sin", "cos", "tan", "asin", "acos", "atan",
        "sinh", "cosh", "tanh",
        "ln", "log", "log10", "log2", "sqrt", "cbrt", "abs",
        "exp", "floor", "ceil", "round", "sign",
        "min", "max", "pow", "fact", "factorial", "ncr", "comb", "npr", "perm", "deg", "rad"
    )

    fun parse(input: String): MathExpr {
        val tokens = tokenize(input)
        if (tokens.isEmpty()) throw IllegalArgumentException("Empty mathematical expression")
        val parser = Parser(tokens)
        val expr = parser.parseExpression()
        if (!parser.isAtEnd()) {
            throw IllegalArgumentException("Unexpected token near '${parser.peek().raw}'")
        }
        return expr
    }

    fun evaluate(input: String, variables: Map<String, Double> = emptyMap()): MathEvalResult {
        val expr = parse(input)
        val value = evalAst(expr, variables)
        return MathEvalResult(value = value, formatted = formatNumber(value))
    }

    fun evalAst(expr: MathExpr, variables: Map<String, Double> = emptyMap()): Double {
        return when (expr) {
            is MathExpr.Num -> expr.value
            is MathExpr.Var -> {
                val lower = expr.name.lowercase()
                variables[expr.name]
                    ?: variables[lower]
                    ?: defaultConstants[lower]
                    ?: throw IllegalArgumentException("Unknown variable '${expr.name}'")
            }
            is MathExpr.Unary -> {
                val inner = evalAst(expr.inner, variables)
                when (expr.op) {
                    '+' -> inner
                    '-' -> -inner
                    '!' -> factorial(inner)
                    else -> throw IllegalArgumentException("Unsupported unary op '${expr.op}'")
                }
            }
            is MathExpr.Binary -> {
                val l = evalAst(expr.left, variables)
                val r = evalAst(expr.right, variables)
                when (expr.op) {
                    '+' -> l + r
                    '-' -> l - r
                    '*' -> l * r
                    '/' -> {
                        if (abs(r) < 1e-15) throw ArithmeticException("Division by zero")
                        l / r
                    }
                    '%' -> l % r
                    '^' -> l.pow(r)
                    else -> throw IllegalArgumentException("Unsupported binary op '${expr.op}'")
                }
            }
            is MathExpr.Call -> evalFunction(expr.name.lowercase(), expr.args.map { evalAst(it, variables) })
        }
    }

    /**
     * Five-point central difference numerical derivative f'(x) with O(h^4) accuracy.
     */
    fun differentiateNumeric(
        input: String,
        variable: String = "x",
        atX: Double,
        variables: Map<String, Double> = emptyMap()
    ): Double {
        val expr = parse(input)
        val h = 1e-4 * max(1.0, abs(atX))
        fun f(x: Double): Double = evalAst(expr, variables + (variable to x))
        val d = (-f(atX + 2 * h) + 8 * f(atX + h) - 8 * f(atX - h) + f(atX - 2 * h)) / (12 * h)
        if (!d.isFinite()) throw ArithmeticException("Derivative undefined at $variable=$atX")
        return d
    }

    /**
     * Composite Simpson's rule definite integral over [lower, upper].
     */
    fun integrateSimpson(
        input: String,
        variable: String = "x",
        lower: Double,
        upper: Double,
        intervals: Int = 400,
        variables: Map<String, Double> = emptyMap()
    ): Double {
        if (lower == upper) return 0.0
        val expr = parse(input)
        val n = if (intervals % 2 == 0) intervals.coerceIn(10, 4000) else (intervals + 1).coerceIn(10, 4000)
        val h = (upper - lower) / n
        fun f(x: Double): Double = evalAst(expr, variables + (variable to x))
        var sum = f(lower) + f(upper)
        for (i in 1 until n) {
            val x = lower + i * h
            sum += (if (i % 2 == 0) 2.0 else 4.0) * f(x)
        }
        val res = sum * h / 3.0
        if (!res.isFinite()) throw ArithmeticException("Integral did not converge on [$lower, $upper]")
        return res
    }

    fun findRootBisection(
        input: String,
        variable: String = "x",
        lower: Double,
        upper: Double,
        tolerance: Double = 1e-7,
        variables: Map<String, Double> = emptyMap()
    ): Double {
        val expr = parse(input)
        fun f(x: Double): Double = evalAst(expr, variables + (variable to x))
        var a = lower
        var b = upper
        var fa = f(a)
        var fb = f(b)
        if (abs(fa) <= tolerance) return a
        if (abs(fb) <= tolerance) return b
        require(fa * fb <= 0.0) { "f(a) and f(b) must have opposite signs on [$lower, $upper]" }
        repeat(80) {
            val mid = 0.5 * (a + b)
            val fm = f(mid)
            if (abs(fm) <= tolerance || abs(b - a) * 0.5 <= tolerance) return mid
            if (fa * fm <= 0.0) {
                b = mid
                fb = fm
            } else {
                a = mid
                fa = fm
            }
        }
        return 0.5 * (a + b)
    }

    fun sampleCurve(
        input: String,
        variable: String = "x",
        xMin: Double,
        xMax: Double,
        samples: Int = 180,
        variables: Map<String, Double> = emptyMap()
    ): List<Pair<Double, Double?>> {
        if (xMax <= xMin || samples < 2) return emptyList()
        val expr = parse(input)
        val step = (xMax - xMin) / (samples - 1)
        return List(samples) { idx ->
            val x = xMin + idx * step
            val y = runCatching { evalAst(expr, variables + (variable to x)) }
                .getOrNull()
                ?.takeIf { it.isFinite() && abs(it) < 1e9 }
            x to y
        }
    }

    fun formatNumber(value: Double): String {
        if (!value.isFinite()) return value.toString()
        val rounded = if (abs(value) < 1e-12) 0.0 else value
        val nearestLong = round(rounded).toLong()
        if (abs(rounded - nearestLong) < 1e-9 && abs(rounded) < 1e14) {
            return nearestLong.toString()
        }
        return String.format(java.util.Locale.US, "%.6g", rounded)
            .replace(Regex("(\\.\\d*?[1-9])0+$"), "$1")
            .replace(Regex("\\.0+$"), "")
    }

    private fun evalFunction(name: String, args: List<Double>): Double {
        fun one(): Double {
            require(args.size == 1) { "$name() expects 1 argument" }
            return args[0]
        }
        fun two(): Pair<Double, Double> {
            require(args.size == 2) { "$name() expects 2 arguments" }
            return args[0] to args[1]
        }
        return when (name) {
            "sin" -> sin(one())
            "cos" -> cos(one())
            "tan" -> tan(one())
            "asin" -> asin(one())
            "acos" -> acos(one())
            "atan" -> atan(one())
            "sinh" -> sinh(one())
            "cosh" -> cosh(one())
            "tanh" -> tanh(one())
            "ln" -> {
                val x = one()
                require(x > 0.0) { "ln() domain requires x > 0" }
                ln(x)
            }
            "log", "log10" -> {
                val x = one()
                require(x > 0.0) { "log() domain requires x > 0" }
                log10(x)
            }
            "log2" -> {
                val x = one()
                require(x > 0.0) { "log2() domain requires x > 0" }
                log2(x)
            }
            "sqrt" -> {
                val x = one()
                require(x >= 0.0) { "sqrt() requires x >= 0" }
                sqrt(x)
            }
            "cbrt" -> cbrt(one())
            "abs" -> abs(one())
            "exp" -> exp(one())
            "floor" -> floor(one())
            "ceil" -> ceil(one())
            "round" -> round(one())
            "sign" -> sign(one())
            "deg" -> Math.toDegrees(one())
            "rad" -> Math.toRadians(one())
            "fact", "factorial" -> factorial(one())
            "min" -> {
                require(args.isNotEmpty()) { "min() expects >= 1 argument" }
                args.min()
            }
            "max" -> {
                require(args.isNotEmpty()) { "max() expects >= 1 argument" }
                args.max()
            }
            "pow" -> {
                val (a, b) = two()
                a.pow(b)
            }
            "ncr", "comb" -> {
                val (n, r) = two()
                combinations(n.toInt(), r.toInt()).toDouble()
            }
            "npr", "perm" -> {
                val (n, r) = two()
                permutations(n.toInt(), r.toInt()).toDouble()
            }
            else -> throw IllegalArgumentException("Unknown function '$name'")
        }
    }

    private fun factorial(x: Double): Double {
        val n = x.toInt()
        require(n >= 0 && abs(x - n) < 1e-9 && n <= 170) { "Factorial requires integer 0..170" }
        var acc = 1.0
        for (i in 2..n) acc *= i
        return acc
    }

    private fun combinations(n: Int, r: Int): Long {
        require(n >= 0 && r in 0..n) { "Invalid nCr($n, $r)" }
        val k = min(r, n - r)
        var res = 1L
        for (i in 1..k) {
            res = res * (n - k + i) / i
        }
        return res
    }

    private fun permutations(n: Int, r: Int): Long {
        require(n >= 0 && r in 0..n) { "Invalid nPr($n, $r)" }
        var res = 1L
        for (i in 0 until r) res *= (n - i)
        return res
    }

    private enum class TokType { NUM, IDENT, OP, LPAREN, RPAREN, COMMA }
    private data class Tok(val type: TokType, val raw: String)

    private fun tokenize(input: String): List<Tok> {
        val rawTokens = mutableListOf<Tok>()
        var i = 0
        val s = input.replace('×', '*').replace('÷', '/').replace('−', '-')
        while (i < s.length) {
            val ch = s[i]
            when {
                ch.isWhitespace() -> i++
                ch.isDigit() || (ch == '.' && i + 1 < s.length && s[i + 1].isDigit()) -> {
                    val start = i
                    while (i < s.length && (s[i].isDigit() || s[i] == '.')) i++
                    if (i < s.length && (s[i] == 'E' || s[i] == 'e') && i + 1 < s.length &&
                        (s[i + 1].isDigit() || s[i + 1] == '+' || s[i + 1] == '-')
                    ) {
                        i++
                        if (i < s.length && (s[i] == '+' || s[i] == '-')) i++
                        while (i < s.length && s[i].isDigit()) i++
                    }
                    rawTokens.add(Tok(TokType.NUM, s.substring(start, i)))
                }
                ch.isLetter() || ch == '_' -> {
                    val start = i
                    while (i < s.length && (s[i].isLetterOrDigit() || s[i] == '_')) i++
                    rawTokens.add(Tok(TokType.IDENT, s.substring(start, i)))
                }
                ch == '(' || ch == '[' -> {
                    rawTokens.add(Tok(TokType.LPAREN, "("))
                    i++
                }
                ch == ')' || ch == ']' -> {
                    rawTokens.add(Tok(TokType.RPAREN, ")"))
                    i++
                }
                ch == ',' -> {
                    rawTokens.add(Tok(TokType.COMMA, ","))
                    i++
                }
                ch in charArrayOf('+', '-', '*', '/', '^', '%', '!') -> {
                    rawTokens.add(Tok(TokType.OP, ch.toString()))
                    i++
                }
                else -> throw IllegalArgumentException("Unexpected character '$ch'")
            }
        }

        // Insert implicit '*' tokens cleanly (e.g., 2x, 3(x+1), (a)(b), 2sin(x))
        val out = mutableListOf<Tok>()
        rawTokens.forEachIndexed { idx, cur ->
            if (idx > 0) {
                val prev = rawTokens[idx - 1]
                val prevEndsValue = prev.type == TokType.NUM ||
                    prev.type == TokType.RPAREN ||
                    (prev.type == TokType.IDENT && !(cur.type == TokType.LPAREN && prev.raw.lowercase() in knownFunctions)) ||
                    (prev.type == TokType.OP && prev.raw == "!")
                val curStartsValue = cur.type == TokType.NUM || cur.type == TokType.IDENT || cur.type == TokType.LPAREN
                if (prevEndsValue && curStartsValue) {
                    out.add(Tok(TokType.OP, "*"))
                }
            }
            out.add(cur)
        }
        return out
    }

    private class Parser(private val tokens: List<Tok>) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= tokens.size
        fun peek(): Tok = tokens[pos]

        fun parseExpression(): MathExpr = parseAdditive()

        private fun parseAdditive(): MathExpr {
            var left = parseMultiplicative()
            while (!isAtEnd() && peek().type == TokType.OP && (peek().raw == "+" || peek().raw == "-")) {
                val op = tokens[pos++].raw[0]
                val right = parseMultiplicative()
                left = MathExpr.Binary(op, left, right)
            }
            return left
        }

        private fun parseMultiplicative(): MathExpr {
            var left = parsePower()
            while (!isAtEnd() && peek().type == TokType.OP && (peek().raw == "*" || peek().raw == "/" || peek().raw == "%")) {
                val op = tokens[pos++].raw[0]
                val right = parsePower()
                left = MathExpr.Binary(op, left, right)
            }
            return left
        }

        private fun parsePower(): MathExpr {
            var left = parseUnary()
            if (!isAtEnd() && peek().type == TokType.OP && peek().raw == "^") {
                pos++
                val right = parsePower()
                left = MathExpr.Binary('^', left, right)
            }
            return left
        }

        private fun parseUnary(): MathExpr {
            if (!isAtEnd() && peek().type == TokType.OP && (peek().raw == "+" || peek().raw == "-")) {
                val op = tokens[pos++].raw[0]
                return MathExpr.Unary(op, parseUnary())
            }
            return parsePostfix()
        }

        private fun parsePostfix(): MathExpr {
            var expr = parsePrimary()
            while (!isAtEnd() && peek().type == TokType.OP && peek().raw == "!") {
                pos++
                expr = MathExpr.Unary('!', expr)
            }
            return expr
        }

        private fun parsePrimary(): MathExpr {
            if (isAtEnd()) throw IllegalArgumentException("Unexpected end of expression")
            val tok = tokens[pos++]
            return when (tok.type) {
                TokType.NUM -> MathExpr.Num(tok.raw.toDouble())
                TokType.LPAREN -> {
                    val inner = parseExpression()
                    if (isAtEnd() || peek().type != TokType.RPAREN) {
                        throw IllegalArgumentException("Expected closing ')'")
                    }
                    pos++
                    inner
                }
                TokType.IDENT -> {
                    if (!isAtEnd() && peek().type == TokType.LPAREN) {
                        pos++
                        val args = mutableListOf<MathExpr>()
                        if (!isAtEnd() && peek().type != TokType.RPAREN) {
                            args.add(parseExpression())
                            while (!isAtEnd() && peek().type == TokType.COMMA) {
                                pos++
                                args.add(parseExpression())
                            }
                        }
                        if (isAtEnd() || peek().type != TokType.RPAREN) {
                            throw IllegalArgumentException("Expected ')' after arguments to ${tok.raw}")
                        }
                        pos++
                        MathExpr.Call(tok.raw, args)
                    } else {
                        MathExpr.Var(tok.raw)
                    }
                }
                else -> throw IllegalArgumentException("Unexpected '${tok.raw}'")
            }
        }
    }
}
