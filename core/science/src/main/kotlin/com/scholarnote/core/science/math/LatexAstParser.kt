package com.scholarnote.core.science.math

sealed interface LatexNode {
    data class Row(val children: List<LatexNode>) : LatexNode
    data class Text(val text: String, val italic: Boolean = false) : LatexNode
    data class Fraction(val numerator: LatexNode, val denominator: LatexNode) : LatexNode
    data class Radical(val body: LatexNode, val degree: LatexNode? = null) : LatexNode
    data class Script(val base: LatexNode, val subscript: LatexNode? = null, val superscript: LatexNode? = null) : LatexNode
    data class BigOperator(val symbol: String, val lower: LatexNode? = null, val upper: LatexNode? = null) : LatexNode
    data class Matrix(val leftDelim: String, val rightDelim: String, val cells: List<List<LatexNode>>) : LatexNode
    data class Accent(val accentMark: String, val body: LatexNode) : LatexNode
}

data class MathKeyboardSymbol(
    val display: String,
    val latexInsert: String,
    val label: String
)

data class EquationTemplate(
    val title: String,
    val subject: String,
    val latex: String
)

/**
 * Pure Kotlin recursive-descent LaTeX parser converting equations into a structured layout AST
 * for crisp offline vector/Compose rendering (no WebView or network required).
 */
object LatexAstParser {

    private val symbolsMap: Map<String, String> = mapOf(
        "alpha" to "α", "beta" to "β", "gamma" to "γ", "delta" to "δ",
        "epsilon" to "ε", "varepsilon" to "ε", "zeta" to "ζ", "eta" to "η",
        "theta" to "θ", "vartheta" to "ϑ", "iota" to "ι", "kappa" to "κ",
        "lambda" to "λ", "mu" to "μ", "nu" to "ν", "xi" to "ξ",
        "pi" to "π", "rho" to "ρ", "sigma" to "σ", "tau" to "τ",
        "upsilon" to "υ", "phi" to "φ", "varphi" to "ϕ", "chi" to "χ",
        "psi" to "ψ", "omega" to "ω",
        "Gamma" to "Γ", "Delta" to "Δ", "Theta" to "Θ", "Lambda" to "Λ",
        "Xi" to "Ξ", "Pi" to "Π", "Sigma" to "Σ", "Phi" to "Φ",
        "Psi" to "Ψ", "Omega" to "Ω",
        "pm" to "±", "mp" to "∓", "times" to "×", "div" to "÷", "cdot" to "·",
        "leq" to "≤", "le" to "≤", "geq" to "≥", "ge" to "≥", "neq" to "≠", "ne" to "≠",
        "approx" to "≈", "equiv" to "≡", "propto" to "∝", "sim" to "∼",
        "infty" to "∞", "partial" to "∂", "nabla" to "∇",
        "forall" to "∀", "exists" to "∃", "in" to "∈", "notin" to "∉",
        "subset" to "⊂", "subseteq" to "⊆", "cup" to "∪", "cap" to "∩",
        "emptyset" to "∅", "to" to "→", "rightarrow" to "→", "leftarrow" to "←",
        "Rightarrow" to "⇒", "Leftrightarrow" to "⇔", "therefore" to "∴",
        "angle" to "∠", "degree" to "°", "circ" to "∘", "perp" to "⊥", "parallel" to "∥"
    )

    private val bigOps: Map<String, String> = mapOf(
        "sum" to "∑",
        "prod" to "∏",
        "int" to "∫",
        "iint" to "∬",
        "oint" to "∮",
        "lim" to "lim",
        "bigcup" to "⋃",
        "bigcap" to "⋂"
    )

    private val namedFuncs: Set<String> = setOf(
        "sin", "cos", "tan", "csc", "sec", "cot", "arcsin", "arccos", "arctan",
        "sinh", "cosh", "tanh", "ln", "log", "exp", "det", "dim", "max", "min", "arg", "mod"
    )

    val symbolKeyboard: List<MathKeyboardSymbol> = listOf(
        MathKeyboardSymbol("a/b", "\\frac{}{}", "Fraction"),
        MathKeyboardSymbol("√x", "\\sqrt{}", "Square Root"),
        MathKeyboardSymbol("xⁿ", "^{}", "Superscript"),
        MathKeyboardSymbol("xᵢ", "_{}", "Subscript"),
        MathKeyboardSymbol("∑", "\\sum_{i=1}^{n}", "Summation"),
        MathKeyboardSymbol("∫", "\\int_{a}^{b}", "Integral"),
        MathKeyboardSymbol("[M]", "\\begin{bmatrix} a & b \\\\ c & d \\end{bmatrix}", "Matrix"),
        MathKeyboardSymbol("π", "\\pi", "Pi"),
        MathKeyboardSymbol("α", "\\alpha", "Alpha"),
        MathKeyboardSymbol("β", "\\beta", "Beta"),
        MathKeyboardSymbol("θ", "\\theta", "Theta"),
        MathKeyboardSymbol("λ", "\\lambda", "Lambda"),
        MathKeyboardSymbol("μ", "\\mu", "Mu"),
        MathKeyboardSymbol("σ", "\\sigma", "Sigma"),
        MathKeyboardSymbol("Δ", "\\Delta", "Delta"),
        MathKeyboardSymbol("∂", "\\partial", "Partial"),
        MathKeyboardSymbol("∇", "\\nabla", "Nabla"),
        MathKeyboardSymbol("∞", "\\infty", "Infinity"),
        MathKeyboardSymbol("±", "\\pm", "Plus Minus"),
        MathKeyboardSymbol("≈", "\\approx", "Approx"),
        MathKeyboardSymbol("≤", "\\leq", "Less or Equal"),
        MathKeyboardSymbol("≥", "\\geq", "Greater or Equal"),
        MathKeyboardSymbol("≠", "\\neq", "Not Equal"),
        MathKeyboardSymbol("→", "\\to", "Arrow"),
        MathKeyboardSymbol("∈", "\\in", "Element Of"),
        MathKeyboardSymbol("x̄", "\\bar{x}", "Bar"),
        MathKeyboardSymbol("β̂", "\\hat{\\beta}", "Hat")
    )

    val academicTemplates: List<EquationTemplate> = listOf(
        EquationTemplate("Quadratic Formula", "Algebra", "x = \\frac{-b \\pm \\sqrt{b^{2} - 4ac}}{2a}"),
        EquationTemplate("Sample Mean", "Statistics", "\\bar{x} = \\frac{1}{n}\\sum_{i=1}^{n} x_{i}"),
        EquationTemplate("Normal Density", "Statistics", "f(x) = \\frac{1}{\\sigma\\sqrt{2\\pi}} e^{-\\frac{1}{2}\\left(\\frac{x-\\mu}{\\sigma}\\right)^{2}}"),
        EquationTemplate("OLS Estimator", "Econometrics", "\\hat{\\beta} = (X^{T}X)^{-1}X^{T}y"),
        EquationTemplate("Euler Identity", "Analysis", "e^{i\\pi} + 1 = 0"),
        EquationTemplate("Taylor Series", "Calculus", "f(x) = \\sum_{n=0}^{\\infty} \\frac{f^{(n)}(a)}{n!}(x - a)^{n}"),
        EquationTemplate("Schrödinger Eq.", "Physics", "i\\hbar\\frac{\\partial \\psi}{\\partial t} = \\hat{H}\\psi"),
        EquationTemplate("Gauss Divergence", "Engineering", "\\iiint_{V} (\\nabla \\cdot F)\\,dV = \\iint_{\\partial V} F \\cdot dS")
    )

    fun parse(latex: String): LatexNode {
        val cleaned = latex.trim()
        if (cleaned.isEmpty()) return LatexNode.Text("")
        val parser = Cursor(cleaned)
        return parser.parseSequence(stopAtBrace = false, stopAtEnv = null)
    }

    private class Cursor(private val s: String) {
        var pos = 0

        fun eof(): Boolean = pos >= s.length
        fun peek(): Char = s[pos]

        fun skipWs() {
            while (!eof() && s[pos].isWhitespace()) pos++
        }

        fun parseSequence(stopAtBrace: Boolean, stopAtEnv: String?): LatexNode {
            val items = mutableListOf<LatexNode>()
            while (!eof()) {
                skipWs()
                if (eof()) break
                val ch = peek()
                if (stopAtBrace && ch == '}') {
                    pos++
                    break
                }
                if (stopAtEnv != null && s.startsWith("\\end{$stopAtEnv}", pos)) {
                    break
                }
                if (stopAtEnv != null && (ch == '&' || s.startsWith("\\\\", pos))) {
                    break
                }
                val atom = parseAtomWithScripts()
                if (atom != null) items.add(atom)
            }
            return when (items.size) {
                0 -> LatexNode.Text("")
                1 -> items[0]
                else -> LatexNode.Row(items)
            }
        }

        private fun parseAtomWithScripts(): LatexNode? {
            val base = parseSingleAtom() ?: return null
            var sub: LatexNode? = null
            var sup: LatexNode? = null
            while (!eof()) {
                skipWs()
                if (eof()) break
                when (peek()) {
                    '_' -> {
                        pos++
                        sub = parseRequiredArg()
                    }
                    '^' -> {
                        pos++
                        sup = parseRequiredArg()
                    }
                    else -> break
                }
            }
            if (base is LatexNode.BigOperator) {
                return base.copy(
                    lower = sub ?: base.lower,
                    upper = sup ?: base.upper
                )
            }
            return if (sub != null || sup != null) {
                LatexNode.Script(base = base, subscript = sub, superscript = sup)
            } else {
                base
            }
        }

        private fun parseSingleAtom(): LatexNode? {
            skipWs()
            if (eof()) return null
            val ch = peek()
            if (ch == '{') {
                pos++
                return parseSequence(stopAtBrace = true, stopAtEnv = null)
            }
            if (ch == '\\') {
                pos++
                if (eof()) return LatexNode.Text("\\")
                val next = peek()
                if (next == '\\') {
                    pos++
                    return LatexNode.Text(" ")
                }
                if (next == ',' || next == ';' || next == ' ') {
                    pos++
                    return LatexNode.Text(" ")
                }
                if (!next.isLetter()) {
                    pos++
                    return LatexNode.Text(next.toString())
                }
                val start = pos
                while (!eof() && s[pos].isLetter()) pos++
                val cmd = s.substring(start, pos)
                return parseCommand(cmd)
            }
            pos++
            return when {
                ch.isLetter() -> LatexNode.Text(ch.toString(), italic = true)
                ch == '=' || ch == '+' || ch == '-' || ch == '<' || ch == '>' ->
                    LatexNode.Text(" $ch ")
                else -> LatexNode.Text(ch.toString(), italic = false)
            }
        }

        private fun parseCommand(cmd: String): LatexNode {
            return when (cmd) {
                "frac", "dfrac", "tfrac" -> {
                    val num = parseRequiredArg()
                    val den = parseRequiredArg()
                    LatexNode.Fraction(num, den)
                }
                "sqrt" -> {
                    skipWs()
                    val deg = if (!eof() && peek() == '[') {
                        pos++
                        val endBracket = s.indexOf(']', pos)
                        if (endBracket > pos) {
                            val degStr = s.substring(pos, endBracket)
                            pos = endBracket + 1
                            parse(degStr)
                        } else null
                    } else null
                    val body = parseRequiredArg()
                    LatexNode.Radical(body = body, degree = deg)
                }
                "bar" -> LatexNode.Accent("‾", parseRequiredArg())
                "hat" -> LatexNode.Accent("^", parseRequiredArg())
                "vec" -> LatexNode.Accent("→", parseRequiredArg())
                "dot" -> LatexNode.Accent("·", parseRequiredArg())
                "text", "mathrm", "mathbf" -> {
                    val inner = parseRequiredArg()
                    LatexNode.Text(flattenText(inner), italic = false)
                }
                "left", "right" -> {
                    skipWs()
                    val delim = if (!eof()) {
                        val c = s[pos++]
                        if (c == '.') "" else if (c == '\\') {
                            while (!eof() && s[pos].isLetter()) pos++
                            ""
                        } else c.toString()
                    } else ""
                    LatexNode.Text(delim)
                }
                "begin" -> {
                    val envName = flattenText(parseRequiredArg()).trim()
                    parseMatrixEnv(envName)
                }
                "iiint" -> LatexNode.BigOperator("∭")
                "hbar" -> LatexNode.Text("ℏ", italic = true)
                in bigOps -> LatexNode.BigOperator(bigOps[cmd] ?: cmd)
                in symbolsMap -> LatexNode.Text(symbolsMap[cmd] ?: cmd)
                in namedFuncs -> LatexNode.Text(cmd, italic = false)
                else -> LatexNode.Text(cmd, italic = false)
            }
        }

        private fun parseMatrixEnv(envName: String): LatexNode {
            val (lDelim, rDelim) = when (envName) {
                "pmatrix" -> "(" to ")"
                "bmatrix" -> "[" to "]"
                "vmatrix" -> "|" to "|"
                "Bmatrix" -> "{" to "}"
                else -> "[" to "]"
            }
            val rows = mutableListOf<List<LatexNode>>()
            var currentRow = mutableListOf<LatexNode>()
            while (!eof()) {
                skipWs()
                if (s.startsWith("\\end{$envName}", pos)) {
                    pos += "\\end{$envName}".length
                    if (currentRow.isNotEmpty()) rows.add(currentRow)
                    break
                }
                val cell = parseSequence(stopAtBrace = false, stopAtEnv = envName)
                currentRow.add(cell)
                skipWs()
                when {
                    !eof() && peek() == '&' -> pos++
                    s.startsWith("\\\\", pos) -> {
                        pos += 2
                        rows.add(currentRow)
                        currentRow = mutableListOf()
                    }
                    s.startsWith("\\end{$envName}", pos) -> {
                        pos += "\\end{$envName}".length
                        rows.add(currentRow)
                        break
                    }
                    else -> {
                        if (currentRow.isNotEmpty()) rows.add(currentRow)
                        break
                    }
                }
            }
            return LatexNode.Matrix(lDelim, rDelim, rows)
        }

        private fun parseRequiredArg(): LatexNode {
            skipWs()
            if (eof()) return LatexNode.Text("")
            return if (peek() == '{') {
                pos++
                parseSequence(stopAtBrace = true, stopAtEnv = null)
            } else {
                parseSingleAtom() ?: LatexNode.Text("")
            }
        }

        private fun flattenText(node: LatexNode): String = when (node) {
            is LatexNode.Text -> node.text
            is LatexNode.Row -> node.children.joinToString("") { flattenText(it) }
            else -> ""
        }
    }
}
