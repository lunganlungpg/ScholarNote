package com.scholarnote.core.science.stats

import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt

data class DescriptiveStatsResult(
    val count: Int,
    val sum: Double,
    val mean: Double,
    val median: Double,
    val modes: List<Double>,
    val min: Double,
    val max: Double,
    val range: Double,
    val sampleVariance: Double,
    val populationVariance: Double,
    val sampleStdDev: Double,
    val populationStdDev: Double,
    val sem: Double,
    val q1: Double,
    val q3: Double,
    val iqr: Double,
    val skewness: Double,
    val excessKurtosis: Double
)

data class TTestResult(
    val meanA: Double,
    val meanB: Double,
    val meanDiff: Double,
    val tStatistic: Double,
    val degreesOfFreedom: Double,
    val pValueTwoTailed: Double,
    val cohensD: Double
)

data class LinearRegressionResult(
    val count: Int,
    val slope: Double,
    val intercept: Double,
    val pearsonR: Double,
    val rSquared: Double,
    val residualStdError: Double,
    val tStatistic: Double,
    val fStatistic: Double,
    val pValue: Double
)

data class OneWayAnovaResult(
    val groupCount: Int,
    val totalCount: Int,
    val ssBetween: Double,
    val ssWithin: Double,
    val dfBetween: Int,
    val dfWithin: Int,
    val msBetween: Double,
    val msWithin: Double,
    val fStatistic: Double,
    val pValue: Double,
    val etaSquared: Double
)

data class ChiSquareResult(
    val statistic: Double,
    val degreesOfFreedom: Int,
    val pValue: Double
)

/**
 * Validated statistical computations (descriptive summary, Welch's t-test, OLS linear regression,
 * One-Way ANOVA, and Chi-Square tests) for offline research analysis.
 */
object StatisticsEngine {

    fun parseNumericSeries(raw: String): List<Double> = raw
        .split(Regex("[,;\\s\\n]+"))
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .map { tok ->
            tok.toDoubleOrNull() ?: throw IllegalArgumentException("Invalid number '$tok'")
        }

    fun describe(values: List<Double>): DescriptiveStatsResult {
        require(values.isNotEmpty()) { "At least 1 numeric value is required" }
        val sorted = values.sorted()
        val n = sorted.size
        val sum = sorted.sum()
        val mean = sum / n
        val median = percentile(sorted, 50.0)
        val q1 = percentile(sorted, 25.0)
        val q3 = percentile(sorted, 75.0)
        val m2 = sorted.sumOf { (it - mean).pow(2) }
        val popVar = m2 / n
        val sampleVar = if (n > 1) m2 / (n - 1) else 0.0
        val popSd = sqrt(popVar)
        val sampleSd = sqrt(sampleVar)
        val sem = if (n > 1) sampleSd / sqrt(n.toDouble()) else 0.0

        val freq = sorted.groupingBy { it }.eachCount()
        val maxCount = freq.values.maxOrNull() ?: 1
        val modes = if (maxCount > 1) freq.filterValues { it == maxCount }.keys.sorted() else emptyList()

        val skewness = if (n >= 3 && sampleSd > 1e-12) {
            val m3Sum = sorted.sumOf { ((it - mean) / sampleSd).pow(3) }
            (n.toDouble() / ((n - 1.0) * (n - 2.0))) * m3Sum
        } else 0.0

        val excessKurtosis = if (n >= 4 && sampleSd > 1e-12) {
            val m4Sum = sorted.sumOf { ((it - mean) / sampleSd).pow(4) }
            val term1 = (n * (n + 1.0)) / ((n - 1.0) * (n - 2.0) * (n - 3.0)) * m4Sum
            val term2 = (3.0 * (n - 1.0).pow(2)) / ((n - 2.0) * (n - 3.0))
            term1 - term2
        } else 0.0

        return DescriptiveStatsResult(
            count = n,
            sum = sum,
            mean = mean,
            median = median,
            modes = modes,
            min = sorted.first(),
            max = sorted.last(),
            range = sorted.last() - sorted.first(),
            sampleVariance = sampleVar,
            populationVariance = popVar,
            sampleStdDev = sampleSd,
            populationStdDev = popSd,
            sem = sem,
            q1 = q1,
            q3 = q3,
            iqr = q3 - q1,
            skewness = skewness,
            excessKurtosis = excessKurtosis
        )
    }

    fun oneSampleTTest(values: List<Double>, hypothesizedMean: Double = 0.0): TTestResult {
        require(values.size >= 2) { "One-sample t-test requires >= 2 values" }
        val stats = describe(values)
        val se = stats.sampleStdDev / sqrt(values.size.toDouble())
        val t = if (se > 1e-15) (stats.mean - hypothesizedMean) / se else 0.0
        val df = (values.size - 1).toDouble()
        val d = if (stats.sampleStdDev > 1e-15) (stats.mean - hypothesizedMean) / stats.sampleStdDev else 0.0
        return TTestResult(
            meanA = stats.mean,
            meanB = hypothesizedMean,
            meanDiff = stats.mean - hypothesizedMean,
            tStatistic = t,
            degreesOfFreedom = df,
            pValueTwoTailed = ProbabilityDistributions.studentTTwoTailedP(t, df),
            cohensD = d
        )
    }

    fun welchTTest(groupA: List<Double>, groupB: List<Double>): TTestResult {
        require(groupA.size >= 2 && groupB.size >= 2) {
            "Two-sample Welch t-test requires >= 2 samples in each group"
        }
        val a = describe(groupA)
        val b = describe(groupB)
        val n1 = groupA.size.toDouble()
        val n2 = groupB.size.toDouble()
        val vn1 = a.sampleVariance / n1
        val vn2 = b.sampleVariance / n2
        val se = sqrt(vn1 + vn2)
        val t = if (se > 1e-15) (a.mean - b.mean) / se else 0.0
        val denom = (vn1 * vn1) / (n1 - 1.0) + (vn2 * vn2) / (n2 - 1.0)
        val df = if (denom > 1e-15) ((vn1 + vn2).pow(2) / denom) else (n1 + n2 - 2.0)
        val pooledSd = sqrt((((n1 - 1.0) * a.sampleVariance) + ((n2 - 1.0) * b.sampleVariance)) / (n1 + n2 - 2.0))
        val d = if (pooledSd > 1e-15) (a.mean - b.mean) / pooledSd else 0.0
        return TTestResult(
            meanA = a.mean,
            meanB = b.mean,
            meanDiff = a.mean - b.mean,
            tStatistic = t,
            degreesOfFreedom = df,
            pValueTwoTailed = ProbabilityDistributions.studentTTwoTailedP(t, df),
            cohensD = d
        )
    }

    fun linearRegression(x: List<Double>, y: List<Double>): LinearRegressionResult {
        require(x.size == y.size && x.size >= 3) {
            "Linear regression requires equal-length (x, y) series of at least 3 pairs"
        }
        val n = x.size
        val meanX = x.average()
        val meanY = y.average()
        var sxx = 0.0
        var syy = 0.0
        var sxy = 0.0
        for (i in 0 until n) {
            val dx = x[i] - meanX
            val dy = y[i] - meanY
            sxx += dx * dx
            syy += dy * dy
            sxy += dx * dy
        }
        require(sxx > 1e-15) { "X values must have non-zero variance" }
        val slope = sxy / sxx
        val intercept = meanY - slope * meanX
        val r = if (syy > 1e-15) (sxy / sqrt(sxx * syy)).coerceIn(-1.0, 1.0) else 0.0
        val rSq = r * r

        var ssRes = 0.0
        for (i in 0 until n) {
            val residual = y[i] - (intercept + slope * x[i])
            ssRes += residual * residual
        }
        val df = (n - 2).toDouble()
        val msRes = ssRes / df
        val residualSe = sqrt(msRes)
        val seSlope = sqrt(msRes / sxx)
        val tStat = if (seSlope > 1e-15) slope / seSlope else 0.0
        val fStat = tStat * tStat
        val pVal = ProbabilityDistributions.studentTTwoTailedP(tStat, df)

        return LinearRegressionResult(
            count = n,
            slope = slope,
            intercept = intercept,
            pearsonR = r,
            rSquared = rSq,
            residualStdError = residualSe,
            tStatistic = tStat,
            fStatistic = fStat,
            pValue = pVal
        )
    }

    fun oneWayAnova(groups: List<List<Double>>): OneWayAnovaResult {
        require(groups.size >= 2 && groups.all { it.isNotEmpty() }) {
            "One-Way ANOVA requires at least 2 non-empty groups"
        }
        val nTotal = groups.sumOf { it.size }
        val dfBetween = groups.size - 1
        val dfWithin = nTotal - groups.size
        require(dfWithin >= 1) { "Insufficient total observations for ANOVA within-group error" }

        val grandMean = groups.flatten().average()
        var ssBetween = 0.0
        var ssWithin = 0.0
        groups.forEach { g ->
            val gm = g.average()
            ssBetween += g.size * (gm - grandMean).pow(2)
            g.forEach { v -> ssWithin += (v - gm).pow(2) }
        }
        val msBetween = ssBetween / dfBetween
        val msWithin = ssWithin / dfWithin
        val f = if (msWithin > 1e-15) msBetween / msWithin else 0.0
        val pVal = ProbabilityDistributions.fDistPValue(f, dfBetween.toDouble(), dfWithin.toDouble())
        val totalSs = ssBetween + ssWithin
        val etaSq = if (totalSs > 1e-15) ssBetween / totalSs else 0.0

        return OneWayAnovaResult(
            groupCount = groups.size,
            totalCount = nTotal,
            ssBetween = ssBetween,
            ssWithin = ssWithin,
            dfBetween = dfBetween,
            dfWithin = dfWithin,
            msBetween = msBetween,
            msWithin = msWithin,
            fStatistic = f,
            pValue = pVal,
            etaSquared = etaSq
        )
    }

    fun chiSquareGoodnessOfFit(observed: List<Double>, expected: List<Double>): ChiSquareResult {
        require(observed.size == expected.size && observed.size >= 2) {
            "Observed and expected frequencies must match and contain >= 2 categories"
        }
        require(expected.all { it > 0.0 }) { "All expected frequencies must be > 0" }
        var chiSq = 0.0
        for (i in observed.indices) {
            chiSq += (observed[i] - expected[i]).pow(2) / expected[i]
        }
        val df = observed.size - 1
        return ChiSquareResult(
            statistic = chiSq,
            degreesOfFreedom = df,
            pValue = ProbabilityDistributions.chiSquarePValue(chiSq, df.toDouble())
        )
    }

    private fun percentile(sorted: List<Double>, p: Double): Double {
        if (sorted.size == 1) return sorted.first()
        val pos = (p / 100.0) * (sorted.size - 1)
        val lo = pos.toInt().coerceIn(0, sorted.lastIndex)
        val hi = (lo + 1).coerceIn(0, sorted.lastIndex)
        val frac = pos - lo
        return sorted[lo] + frac * (sorted[hi] - sorted[lo])
    }
}
