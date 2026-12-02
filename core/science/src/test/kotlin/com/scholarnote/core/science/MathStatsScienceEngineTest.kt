package com.scholarnote.core.science

import com.scholarnote.core.science.domains.ScienceDomainEngine
import com.scholarnote.core.science.math.LatexAstParser
import com.scholarnote.core.science.math.LatexNode
import com.scholarnote.core.science.math.MathExpressionEngine
import com.scholarnote.core.science.math.MatrixEngine
import com.scholarnote.core.science.stats.ProbabilityDistributions
import com.scholarnote.core.science.stats.StatisticsEngine
import kotlin.math.PI
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MathStatsScienceEngineTest {

    @Test
    fun `math parser evaluates implicit multiplication calculus derivative integral and roots`() {
        assertEquals(14.0, MathExpressionEngine.evaluate("2 + 3 * 4").value, 1e-9)
        assertEquals(21.0, MathExpressionEngine.evaluate("2(x + 3) + x^2", mapOf("x" to 3.0)).value, 1e-9)
        assertEquals(120.0, MathExpressionEngine.evaluate("5!").value, 1e-9)
        assertEquals(0.0, MathExpressionEngine.evaluate("sin(pi)").value, 1e-9)

        // d/dx (x^3) at x=2 -> 12
        val deriv = MathExpressionEngine.differentiateNumeric("x^3", "x", atX = 2.0)
        assertEquals(12.0, deriv, 1e-6)

        // integral_0^pi sin(x) dx -> 2
        val integral = MathExpressionEngine.integrateSimpson("sin(x)", "x", lower = 0.0, upper = PI)
        assertEquals(2.0, integral, 1e-6)

        // Root of x^2 - 9 on [0, 5] -> 3
        val root = MathExpressionEngine.findRootBisection("x^2 - 9", "x", lower = 0.0, upper = 5.0)
        assertEquals(3.0, root, 1e-6)
    }

    @Test
    fun `matrix engine computes determinant inverse and solves linear system Ax equals b`() {
        val a = MatrixEngine.parse("2, 1; 5, 3")
        assertEquals(1.0, MatrixEngine.determinant(a), 1e-9)
        val inv = MatrixEngine.inverse(a)
        assertEquals(3.0, inv.data[0][0], 1e-9)
        assertEquals(-1.0, inv.data[0][1], 1e-9)
        assertEquals(-5.0, inv.data[1][0], 1e-9)
        assertEquals(2.0, inv.data[1][1], 1e-9)

        val sol = MatrixEngine.solveLinearSystem(a, listOf(4.0, 11.0))
        assertEquals(1.0, sol[0], 1e-9)
        assertEquals(2.0, sol[1], 1e-9)
    }

    @Test
    fun `latex parser produces structured fractions radicals integrals and matrices`() {
        val ast = LatexAstParser.parse("\\frac{-b \\pm \\sqrt{b^{2} - 4ac}}{2a}")
        assertTrue(ast is LatexNode.Fraction)

        val sumAst = LatexAstParser.parse("\\sum_{i=1}^{n} x_{i}")
        assertTrue(sumAst is LatexNode.Row)

        val matAst = LatexAstParser.parse("\\begin{bmatrix} 1 & 2 \\\\ 3 & 4 \\end{bmatrix}")
        assertTrue(matAst is LatexNode.Matrix)
        assertEquals(2, (matAst as LatexNode.Matrix).cells.size)
    }

    @Test
    fun `statistics distributions and inferential tests match textbook precision`() {
        assertEquals(0.8413447, ProbabilityDistributions.normalCdf(1.0), 1e-6)
        assertEquals(1.959964, ProbabilityDistributions.normalInvCdf(0.975), 1e-4)
        assertEquals(0.05, ProbabilityDistributions.chiSquarePValue(3.841459, 1.0), 1e-4)

        val desc = StatisticsEngine.describe(listOf(2.0, 4.0, 4.0, 4.0, 5.0, 5.0, 7.0, 9.0))
        assertEquals(8, desc.count)
        assertEquals(5.0, desc.mean, 1e-9)
        assertEquals(4.5, desc.median, 1e-9)
        assertEquals(2.0, desc.populationStdDev, 1e-9)

        val reg = StatisticsEngine.linearRegression(listOf(1.0, 2.0, 3.0, 4.0), listOf(3.0, 5.0, 7.0, 9.0))
        assertEquals(2.0, reg.slope, 1e-9)
        assertEquals(1.0, reg.intercept, 1e-9)
        assertEquals(1.0, reg.rSquared, 1e-9)

        val anova = StatisticsEngine.oneWayAnova(
            listOf(
                listOf(4.0, 5.0, 6.0),
                listOf(9.0, 10.0, 11.0),
                listOf(14.0, 15.0, 16.0)
            )
        )
        assertEquals(2, anova.dfBetween)
        assertEquals(6, anova.dfWithin)
        assertEquals(75.0, anova.fStatistic, 1e-6)
        assertTrue(anova.pValue < 0.001)

        val t = StatisticsEngine.welchTTest(listOf(10.0, 12.0, 11.0, 13.0), listOf(5.0, 6.0, 4.0, 5.0))
        assertTrue(t.tStatistic > 5.0)
        assertTrue(t.pValueTwoTailed < 0.01)
    }

    @Test
    fun `science chemistry biology and agronomy solvers compute accurate results`() {
        assertEquals(212.0, ScienceDomainEngine.convertUnit(100.0, "°C", "°F"), 1e-6)
        assertEquals(2.47105, ScienceDomainEngine.convertUnit(1.0, "ha", "ac"), 1e-4)

        val h2so4 = ScienceDomainEngine.calculateMolarMass("H2SO4")
        assertEquals(98.079, h2so4.totalGramsPerMol, 0.05)

        val caoh2 = ScienceDomainEngine.calculateMolarMass("Ca(OH)2")
        assertEquals(74.093, caoh2.totalGramsPerMol, 0.05)

        val punnett = ScienceDomainEngine.monohybridPunnettSquare("Aa", "Aa")
        assertEquals(3, punnett.dominantRatio)
        assertEquals(1, punnett.recessiveRatio)

        val fert = ScienceDomainEngine.calculateFertilizerBlend(2.0, 120.0, 60.0, 40.0)
        assertTrue(fert.dapKg > 200.0 && fert.ureaKg > 400.0 && fert.mopKg > 130.0)
    }
}
