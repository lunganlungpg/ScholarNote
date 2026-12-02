package com.scholarnote.core.science.stats

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Pure Kotlin numerical probability density, cumulative distribution, and inverse quantile
 * implementations backed by Lanczos log-gamma and Lentz regularized Beta/Gamma expansions.
 */
object ProbabilityDistributions {

    private val lanczosCoeffs = doubleArrayOf(
        676.5203681218851,
        -1259.1392167224028,
        771.3234287776531,
        -176.6150291621406,
        12.507343278686905,
        -0.13857109526572012,
        9.984369578019572e-6,
        1.5056327351493116e-7
    )

    fun logGamma(z: Double): Double {
        require(z > 0.0) { "logGamma requires z > 0" }
        var x = z
        if (x < 0.5) {
            return ln(PI / kotlin.math.sin(PI * x)) - logGamma(1.0 - x)
        }
        x -= 1.0
        var sum = 0.9999999999998099
        for (i in lanczosCoeffs.indices) {
            sum += lanczosCoeffs[i] / (x + i + 1)
        }
        val t = x + lanczosCoeffs.size - 0.5
        return 0.5 * ln(2.0 * PI) + (x + 0.5) * ln(t) - t + ln(sum)
    }

    fun normalPdf(x: Double, mean: Double = 0.0, sd: Double = 1.0): Double {
        require(sd > 0.0) { "Standard deviation must be > 0" }
        val z = (x - mean) / sd
        return exp(-0.5 * z * z) / (sd * sqrt(2.0 * PI))
    }

    fun normalCdf(x: Double, mean: Double = 0.0, sd: Double = 1.0): Double {
        require(sd > 0.0) { "Standard deviation must be > 0" }
        val z = (x - mean) / sd
        return 0.5 * (1.0 + erf(z / sqrt(2.0)))
    }

    /**
     * Acklam's rational approximation for standard normal inverse CDF (z-quantile).
     */
    fun normalInvCdf(p: Double): Double {
        require(p > 0.0 && p < 1.0) { "Probability must be in (0, 1)" }
        val a = doubleArrayOf(
            -3.969683028665376e+01, 2.209460984245205e+02, -2.759285104469687e+02,
            1.383577518672690e+02, -3.066479806614716e+01, 2.506628277459239e+00
        )
        val b = doubleArrayOf(
            -5.447609879822406e+01, 1.615858368580409e+02, -1.556989798598866e+02,
            6.680131188771972e+01, -1.328068155288572e+01
        )
        val c = doubleArrayOf(
            -7.784894002430293e-03, -3.223964580411365e-01, -2.400758277161838e+00,
            -2.549732539343734e+00, 4.374664141464968e+00, 2.938163982698783e+00
        )
        val d = doubleArrayOf(
            7.784695709041462e-03, 3.224671290700398e-01,
            2.445134137142996e+00, 3.754408661907416e+00
        )
        val pLow = 0.02425
        val pHigh = 1.0 - pLow
        return when {
            p < pLow -> {
                val q = sqrt(-2.0 * ln(p))
                (((((c[0] * q + c[1]) * q + c[2]) * q + c[3]) * q + c[4]) * q + c[5]) /
                    ((((d[0] * q + d[1]) * q + d[2]) * q + d[3]) * q + 1.0)
            }
            p <= pHigh -> {
                val q = p - 0.5
                val r = q * q
                (((((a[0] * r + a[1]) * r + a[2]) * r + a[3]) * r + a[4]) * r + a[5]) * q /
                    (((((b[0] * r + b[1]) * r + b[2]) * r + b[3]) * r + b[4]) * r + 1.0)
            }
            else -> {
                val q = sqrt(-2.0 * ln(1.0 - p))
                -(((((c[0] * q + c[1]) * q + c[2]) * q + c[3]) * q + c[4]) * q + c[5]) /
                    ((((d[0] * q + d[1]) * q + d[2]) * q + d[3]) * q + 1.0)
            }
        }
    }

    fun studentTPdf(t: Double, df: Double): Double {
        require(df > 0.0) { "Degrees of freedom must be > 0" }
        val logCoef = logGamma((df + 1.0) / 2.0) - logGamma(df / 2.0) - 0.5 * ln(df * PI)
        return exp(logCoef - ((df + 1.0) / 2.0) * ln(1.0 + t * t / df))
    }

    fun studentTCdf(t: Double, df: Double): Double {
        require(df > 0.0) { "Degrees of freedom must be > 0" }
        val x = df / (df + t * t)
        val ib = regularizedBeta(x, df / 2.0, 0.5)
        return if (t >= 0.0) 1.0 - 0.5 * ib else 0.5 * ib
    }

    fun studentTTwoTailedP(t: Double, df: Double): Double {
        require(df > 0.0) { "Degrees of freedom must be > 0" }
        val x = df / (df + t * t)
        return regularizedBeta(x, df / 2.0, 0.5).coerceIn(0.0, 1.0)
    }

    fun chiSquarePdf(x: Double, df: Double): Double {
        require(df > 0.0) { "Degrees of freedom must be > 0" }
        if (x <= 0.0) return 0.0
        val k = df / 2.0
        return exp((k - 1.0) * ln(x) - x / 2.0 - k * ln(2.0) - logGamma(k))
    }

    fun chiSquareCdf(x: Double, df: Double): Double {
        require(df > 0.0) { "Degrees of freedom must be > 0" }
        if (x <= 0.0) return 0.0
        return regularizedGammaP(df / 2.0, x / 2.0).coerceIn(0.0, 1.0)
    }

    fun chiSquarePValue(chiSq: Double, df: Double): Double =
        (1.0 - chiSquareCdf(chiSq, df)).coerceIn(0.0, 1.0)

    fun fDistCdf(x: Double, df1: Double, df2: Double): Double {
        require(df1 > 0.0 && df2 > 0.0) { "F degrees of freedom must be > 0" }
        if (x <= 0.0) return 0.0
        val num = df1 * x
        return regularizedBeta(num / (num + df2), df1 / 2.0, df2 / 2.0).coerceIn(0.0, 1.0)
    }

    fun fDistPValue(fStat: Double, df1: Double, df2: Double): Double =
        (1.0 - fDistCdf(fStat, df1, df2)).coerceIn(0.0, 1.0)

    fun binomialPmf(k: Int, n: Int, p: Double): Double {
        require(n >= 0 && k in 0..n && p in 0.0..1.0) { "Invalid Binomial parameters" }
        if (p == 0.0) return if (k == 0) 1.0 else 0.0
        if (p == 1.0) return if (k == n) 1.0 else 0.0
        val logCoef = logGamma(n + 1.0) - logGamma(k + 1.0) - logGamma((n - k) + 1.0)
        return exp(logCoef + k * ln(p) + (n - k) * ln(1.0 - p))
    }

    fun binomialCdf(k: Int, n: Int, p: Double): Double {
        var sum = 0.0
        for (i in 0..k.coerceAtMost(n)) sum += binomialPmf(i, n, p)
        return sum.coerceIn(0.0, 1.0)
    }

    fun poissonPmf(k: Int, lambda: Double): Double {
        require(k >= 0 && lambda > 0.0) { "Invalid Poisson parameters" }
        return exp(k * ln(lambda) - lambda - logGamma(k + 1.0))
    }

    fun poissonCdf(k: Int, lambda: Double): Double {
        var sum = 0.0
        for (i in 0..k) sum += poissonPmf(i, lambda)
        return sum.coerceIn(0.0, 1.0)
    }

    private fun erf(x: Double): Double {
        val sign = if (x < 0) -1.0 else 1.0
        val ax = abs(x)
        val t = 1.0 / (1.0 + 0.3275911 * ax)
        val poly = (((((1.061405429 * t - 1.453152027) * t + 1.421413741) * t - 0.284496736) * t + 0.254829592) * t)
        return sign * (1.0 - poly * exp(-ax * ax))
    }

    private fun regularizedGammaP(a: Double, x: Double): Double {
        if (x < a + 1.0) {
            var ap = a
            var sum = 1.0 / a
            var del = sum
            for (n in 1..200) {
                ap += 1.0
                del *= x / ap
                sum += del
                if (abs(del) < abs(sum) * 1e-12) break
            }
            return sum * exp(-x + a * ln(x) - logGamma(a))
        } else {
            var b = x + 1.0 - a
            var c = 1.0 / 1e-30
            var d = 1.0 / b
            var h = d
            for (i in 1..200) {
                val an = -i * (i - a)
                b += 2.0
                d = an * d + b
                if (abs(d) < 1e-30) d = 1e-30
                c = b + an / c
                if (abs(c) < 1e-30) c = 1e-30
                d = 1.0 / d
                val del = d * c
                h *= del
                if (abs(del - 1.0) < 1e-12) break
            }
            return 1.0 - exp(-x + a * ln(x) - logGamma(a)) * h
        }
    }

    private fun regularizedBeta(x: Double, a: Double, b: Double): Double {
        if (x <= 0.0) return 0.0
        if (x >= 1.0) return 1.0
        val bt = exp(logGamma(a + b) - logGamma(a) - logGamma(b) + a * ln(x) + b * ln(1.0 - x))
        return if (x < (a + 1.0) / (a + b + 2.0)) {
            bt * betacf(x, a, b) / a
        } else {
            1.0 - bt * betacf(1.0 - x, b, a) / b
        }
    }

    private fun betacf(x: Double, a: Double, b: Double): Double {
        val maxIter = 200
        val eps = 1e-12
        val fpMin = 1e-30
        val qab = a + b
        val qap = a + 1.0
        val qam = a - 1.0
        var c = 1.0
        var d = 1.0 - qab * x / qap
        if (abs(d) < fpMin) d = fpMin
        d = 1.0 / d
        var h = d
        for (m in 1..maxIter) {
            val m2 = 2 * m
            var aa = m * (b - m) * x / ((qam + m2) * (a + m2))
            d = 1.0 + aa * d
            if (abs(d) < fpMin) d = fpMin
            c = 1.0 + aa / c
            if (abs(c) < fpMin) c = fpMin
            d = 1.0 / d
            h *= d * c
            aa = -(a + m) * (qab + m) * x / ((a + m2) * (qap + m2))
            d = 1.0 + aa * d
            if (abs(d) < fpMin) d = fpMin
            c = 1.0 + aa / c
            if (abs(c) < fpMin) c = fpMin
            d = 1.0 / d
            val del = d * c
            h *= del
            if (abs(del - 1.0) < eps) break
        }
        return h
    }
}
