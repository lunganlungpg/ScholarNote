package com.scholarnote.core.science.math

import kotlin.math.abs
import kotlin.math.sqrt

data class ScholarMatrix(
    val rows: Int,
    val cols: Int,
    val data: List<List<Double>>
) {
    init {
        require(rows > 0 && cols > 0 && data.size == rows && data.all { it.size == cols }) {
            "Matrix dimensions mismatch"
        }
    }

    fun format(): String = data.joinToString("\n") { row ->
        row.joinToString("   ") { MathExpressionEngine.formatNumber(it) }
    }

    fun toLatex(): String = buildString {
        append("\\begin{bmatrix}")
        data.forEachIndexed { r, row ->
            append(row.joinToString(" & ") { MathExpressionEngine.formatNumber(it) })
            if (r < data.lastIndex) append(" \\\\ ")
        }
        append("\\end{bmatrix}")
    }
}

object MatrixEngine {

    /**
     * Parses rows delimited by newlines or ';' and columns delimited by commas or whitespace.
     */
    fun parse(text: String): ScholarMatrix {
        val rowStrings = text.trim()
            .split('\n', ';')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        require(rowStrings.isNotEmpty()) { "Matrix cannot be empty" }
        val parsed = rowStrings.map { line ->
            line.split(Regex("[,\\s]+"))
                .filter { it.isNotBlank() }
                .map { token ->
                    token.toDoubleOrNull()
                        ?: throw IllegalArgumentException("Invalid matrix number '$token'")
                }
        }
        val cols = parsed.first().size
        require(cols > 0 && parsed.all { it.size == cols }) {
            "Every matrix row must have the same number of columns"
        }
        return ScholarMatrix(parsed.size, cols, parsed)
    }

    fun add(a: ScholarMatrix, b: ScholarMatrix): ScholarMatrix {
        require(a.rows == b.rows && a.cols == b.cols) { "Addition requires matching dimensions" }
        return ScholarMatrix(
            a.rows,
            a.cols,
            List(a.rows) { r -> List(a.cols) { c -> a.data[r][c] + b.data[r][c] } }
        )
    }

    fun subtract(a: ScholarMatrix, b: ScholarMatrix): ScholarMatrix {
        require(a.rows == b.rows && a.cols == b.cols) { "Subtraction requires matching dimensions" }
        return ScholarMatrix(
            a.rows,
            a.cols,
            List(a.rows) { r -> List(a.cols) { c -> a.data[r][c] - b.data[r][c] } }
        )
    }

    fun multiply(a: ScholarMatrix, b: ScholarMatrix): ScholarMatrix {
        require(a.cols == b.rows) { "Multiplication requires A.cols (${a.cols}) == B.rows (${b.rows})" }
        return ScholarMatrix(
            a.rows,
            b.cols,
            List(a.rows) { r ->
                List(b.cols) { c ->
                    var sum = 0.0
                    for (k in 0 until a.cols) sum += a.data[r][k] * b.data[k][c]
                    sum
                }
            }
        )
    }

    fun transpose(a: ScholarMatrix): ScholarMatrix = ScholarMatrix(
        a.cols,
        a.rows,
        List(a.cols) { c -> List(a.rows) { r -> a.data[r][c] } }
    )

    fun trace(a: ScholarMatrix): Double {
        require(a.rows == a.cols) { "Trace requires a square matrix" }
        return (0 until a.rows).sumOf { a.data[it][it] }
    }

    fun frobeniusNorm(a: ScholarMatrix): Double =
        sqrt(a.data.flatten().sumOf { it * it })

    fun determinant(a: ScholarMatrix): Double {
        require(a.rows == a.cols) { "Determinant requires a square matrix" }
        val n = a.rows
        val m = Array(n) { r -> a.data[r].toDoubleArray() }
        var det = 1.0
        for (col in 0 until n) {
            var pivot = col
            for (r in col + 1 until n) {
                if (abs(m[r][col]) > abs(m[pivot][col])) pivot = r
            }
            if (abs(m[pivot][col]) < 1e-12) return 0.0
            if (pivot != col) {
                val tmp = m[col]
                m[col] = m[pivot]
                m[pivot] = tmp
                det = -det
            }
            det *= m[col][col]
            for (r in col + 1 until n) {
                val factor = m[r][col] / m[col][col]
                for (k in col until n) {
                    m[r][k] -= factor * m[col][k]
                }
            }
        }
        return det
    }

    fun inverse(a: ScholarMatrix): ScholarMatrix {
        require(a.rows == a.cols) { "Inverse requires a square matrix" }
        val n = a.rows
        val aug = Array(n) { r ->
            DoubleArray(2 * n) { c ->
                when {
                    c < n -> a.data[r][c]
                    c - n == r -> 1.0
                    else -> 0.0
                }
            }
        }
        for (col in 0 until n) {
            var pivot = col
            for (r in col + 1 until n) {
                if (abs(aug[r][col]) > abs(aug[pivot][col])) pivot = r
            }
            if (abs(aug[pivot][col]) < 1e-12) throw IllegalArgumentException("Matrix is singular (det = 0)")
            if (pivot != col) {
                val tmp = aug[col]
                aug[col] = aug[pivot]
                aug[pivot] = tmp
            }
            val diag = aug[col][col]
            for (k in 0 until 2 * n) aug[col][k] /= diag
            for (r in 0 until n) {
                if (r != col && abs(aug[r][col]) > 1e-15) {
                    val factor = aug[r][col]
                    for (k in 0 until 2 * n) {
                        aug[r][k] -= factor * aug[col][k]
                    }
                }
            }
        }
        return ScholarMatrix(n, n, List(n) { r -> aug[r].copyOfRange(n, 2 * n).toList() })
    }

    fun solveLinearSystem(a: ScholarMatrix, b: List<Double>): List<Double> {
        require(a.rows == a.cols && b.size == a.rows) { "Linear system Ax=b dimensions mismatch" }
        val inv = inverse(a)
        val bMat = ScholarMatrix(b.size, 1, b.map { listOf(it) })
        return multiply(inv, bMat).data.map { it[0] }
    }
}
