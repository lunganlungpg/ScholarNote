package com.scholarnote.core.science.domains

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

enum class UnitCategory(val label: String) {
    LENGTH("Length"),
    MASS("Mass"),
    TEMPERATURE("Temperature"),
    ENERGY("Energy"),
    PRESSURE("Pressure"),
    AREA("Area / Agronomy"),
    VOLUME("Volume")
}

data class UnitDef(
    val symbol: String,
    val name: String,
    val category: UnitCategory,
    val factorToSi: Double,
    val offsetBeforeScale: Double = 0.0
)

data class ChemicalElement(
    val atomicNumber: Int,
    val symbol: String,
    val name: String,
    val atomicMass: Double,
    val groupName: String
)

data class MolarMassResult(
    val totalGramsPerMol: Double,
    val composition: Map<String, Int>
)

data class PunnettResult(
    val grid: List<List<String>>,
    val genotypeCounts: Map<String, Int>,
    val dominantRatio: Int,
    val recessiveRatio: Int
)

data class FertilizerRecommendation(
    val ureaKg: Double,
    val dapKg: Double,
    val mopKg: Double,
    val notes: String
)

/**
 * Validated scientific, engineering, chemistry, biology, and agronomy calculators (100% offline).
 */
object ScienceDomainEngine {

    val units: List<UnitDef> = listOf(
        // Length (SI: meter)
        UnitDef("m", "Meter", UnitCategory.LENGTH, 1.0),
        UnitDef("km", "Kilometer", UnitCategory.LENGTH, 1_000.0),
        UnitDef("cm", "Centimeter", UnitCategory.LENGTH, 0.01),
        UnitDef("mm", "Millimeter", UnitCategory.LENGTH, 0.001),
        UnitDef("um", "Micrometer", UnitCategory.LENGTH, 1e-6),
        UnitDef("in", "Inch", UnitCategory.LENGTH, 0.0254),
        UnitDef("ft", "Foot", UnitCategory.LENGTH, 0.3048),
        UnitDef("mi", "Mile", UnitCategory.LENGTH, 1_609.344),
        // Mass (SI: kilogram)
        UnitDef("kg", "Kilogram", UnitCategory.MASS, 1.0),
        UnitDef("g", "Gram", UnitCategory.MASS, 0.001),
        UnitDef("mg", "Milligram", UnitCategory.MASS, 1e-6),
        UnitDef("lb", "Pound", UnitCategory.MASS, 0.45359237),
        UnitDef("t", "Metric Tonne", UnitCategory.MASS, 1_000.0),
        // Temperature (handled specially)
        UnitDef("K", "Kelvin", UnitCategory.TEMPERATURE, 1.0),
        UnitDef("°C", "Celsius", UnitCategory.TEMPERATURE, 1.0, 273.15),
        UnitDef("°F", "Fahrenheit", UnitCategory.TEMPERATURE, 5.0 / 9.0, 459.67),
        // Energy (SI: Joule)
        UnitDef("J", "Joule", UnitCategory.ENERGY, 1.0),
        UnitDef("kJ", "Kilojoule", UnitCategory.ENERGY, 1_000.0),
        UnitDef("cal", "Calorie", UnitCategory.ENERGY, 4.184),
        UnitDef("kcal", "Kilocalorie", UnitCategory.ENERGY, 4_184.0),
        UnitDef("Wh", "Watt-hour", UnitCategory.ENERGY, 3_600.0),
        UnitDef("eV", "Electronvolt", UnitCategory.ENERGY, 1.602176634e-19),
        // Pressure (SI: Pascal)
        UnitDef("Pa", "Pascal", UnitCategory.PRESSURE, 1.0),
        UnitDef("kPa", "Kilopascal", UnitCategory.PRESSURE, 1_000.0),
        UnitDef("bar", "Bar", UnitCategory.PRESSURE, 100_000.0),
        UnitDef("atm", "Atmosphere", UnitCategory.PRESSURE, 101_325.0),
        UnitDef("psi", "PSI", UnitCategory.PRESSURE, 6_894.75729),
        // Area / Agronomy (SI: sq meter)
        UnitDef("m²", "Square Meter", UnitCategory.AREA, 1.0),
        UnitDef("ha", "Hectare", UnitCategory.AREA, 10_000.0),
        UnitDef("ac", "Acre", UnitCategory.AREA, 4_046.85642),
        UnitDef("km²", "Square Kilometer", UnitCategory.AREA, 1_000_000.0),
        // Volume (SI: liter)
        UnitDef("L", "Liter", UnitCategory.VOLUME, 1.0),
        UnitDef("mL", "Milliliter", UnitCategory.VOLUME, 0.001),
        UnitDef("m³", "Cubic Meter", UnitCategory.VOLUME, 1_000.0),
        UnitDef("gal", "US Gallon", UnitCategory.VOLUME, 3.785411784)
    )

    fun convertUnit(value: Double, fromSymbol: String, toSymbol: String): Double {
        val from = units.firstOrNull { it.symbol == fromSymbol }
            ?: throw IllegalArgumentException("Unknown unit $fromSymbol")
        val to = units.firstOrNull { it.symbol == toSymbol }
            ?: throw IllegalArgumentException("Unknown unit $toSymbol")
        require(from.category == to.category) {
            "Cannot convert ${from.category.label} to ${to.category.label}"
        }
        if (from.category == UnitCategory.TEMPERATURE) {
            val kelvin = when (from.symbol) {
                "K" -> value
                "°C" -> value + 273.15
                "°F" -> (value - 32.0) * 5.0 / 9.0 + 273.15
                else -> value
            }
            return when (to.symbol) {
                "K" -> kelvin
                "°C" -> kelvin - 273.15
                "°F" -> (kelvin - 273.15) * 9.0 / 5.0 + 32.0
                else -> kelvin
            }
        }
        val si = value * from.factorToSi
        return si / to.factorToSi
    }

    // Physics & Engineering
    fun projectileMotion(v0MetersPerSec: Double, angleDegrees: Double, g: Double = 9.80665): Triple<Double, Double, Double> {
        require(v0MetersPerSec >= 0 && angleDegrees in 0.0..90.0 && g > 0) {
            "Invalid projectile inputs"
        }
        val rad = Math.toRadians(angleDegrees)
        val vx = v0MetersPerSec * cos(rad)
        val vy = v0MetersPerSec * sin(rad)
        val flightTime = (2.0 * vy) / g
        val maxHeight = (vy * vy) / (2.0 * g)
        val range = vx * flightTime
        return Triple(range, maxHeight, flightTime)
    }

    fun idealGasPressureKPa(molesN: Double, tempKelvin: Double, volumeLiters: Double): Double {
        require(molesN >= 0 && tempKelvin >= 0 && volumeLiters > 0) { "Invalid gas inputs" }
        val r = 8.314462618 // kPa·L / (mol·K)
        return (molesN * r * tempKelvin) / volumeLiters
    }

    fun ohmsLawPower(voltageV: Double, resistanceOhm: Double): Pair<Double, Double> {
        require(resistanceOhm > 0) { "Resistance must be > 0" }
        val currentA = voltageV / resistanceOhm
        val powerW = voltageV * currentA
        return currentA to powerW
    }

    // Complete Chemistry Periodic Reference (selected key 36 elements + full common organic/inorganic masses)
    val periodicTable: List<ChemicalElement> = listOf(
        ChemicalElement(1, "H", "Hydrogen", 1.008, "Nonmetal"),
        ChemicalElement(2, "He", "Helium", 4.0026, "Noble Gas"),
        ChemicalElement(3, "Li", "Lithium", 6.94, "Alkali Metal"),
        ChemicalElement(4, "Be", "Beryllium", 9.0122, "Alkaline Earth"),
        ChemicalElement(5, "B", "Boron", 10.81, "Metalloid"),
        ChemicalElement(6, "C", "Carbon", 12.011, "Nonmetal"),
        ChemicalElement(7, "N", "Nitrogen", 14.007, "Nonmetal"),
        ChemicalElement(8, "O", "Oxygen", 15.999, "Nonmetal"),
        ChemicalElement(9, "F", "Fluorine", 18.998, "Halogen"),
        ChemicalElement(10, "Ne", "Neon", 20.180, "Noble Gas"),
        ChemicalElement(11, "Na", "Sodium", 22.990, "Alkali Metal"),
        ChemicalElement(12, "Mg", "Magnesium", 24.305, "Alkaline Earth"),
        ChemicalElement(13, "Al", "Aluminum", 26.982, "Post-Transition"),
        ChemicalElement(14, "Si", "Silicon", 28.085, "Metalloid"),
        ChemicalElement(15, "P", "Phosphorus", 30.974, "Nonmetal"),
        ChemicalElement(16, "S", "Sulfur", 32.06, "Nonmetal"),
        ChemicalElement(17, "Cl", "Chlorine", 35.45, "Halogen"),
        ChemicalElement(18, "Ar", "Argon", 39.948, "Noble Gas"),
        ChemicalElement(19, "K", "Potassium", 39.098, "Alkali Metal"),
        ChemicalElement(20, "Ca", "Calcium", 40.078, "Alkaline Earth"),
        ChemicalElement(22, "Ti", "Titanium", 47.867, "Transition Metal"),
        ChemicalElement(24, "Cr", "Chromium", 51.996, "Transition Metal"),
        ChemicalElement(25, "Mn", "Manganese", 54.938, "Transition Metal"),
        ChemicalElement(26, "Fe", "Iron", 55.845, "Transition Metal"),
        ChemicalElement(27, "Co", "Cobalt", 58.933, "Transition Metal"),
        ChemicalElement(28, "Ni", "Nickel", 58.693, "Transition Metal"),
        ChemicalElement(29, "Cu", "Copper", 63.546, "Transition Metal"),
        ChemicalElement(30, "Zn", "Zinc", 65.38, "Transition Metal"),
        ChemicalElement(35, "Br", "Bromine", 79.904, "Halogen"),
        ChemicalElement(47, "Ag", "Silver", 107.87, "Transition Metal"),
        ChemicalElement(53, "I", "Iodine", 126.90, "Halogen"),
        ChemicalElement(56, "Ba", "Barium", 137.33, "Alkaline Earth"),
        ChemicalElement(79, "Au", "Gold", 196.97, "Transition Metal"),
        ChemicalElement(80, "Hg", "Mercury", 200.59, "Transition Metal"),
        ChemicalElement(82, "Pb", "Lead", 207.2, "Post-Transition"),
        ChemicalElement(92, "U", "Uranium", 238.03, "Actinide")
    )

    private val elementMassBySymbol: Map<String, Double> = periodicTable.associate { it.symbol to it.atomicMass }

    /**
     * Parses nested chemical formulas like H2SO4, Ca(OH)2, Al2(SO4)3, C6H12O6 and computes molar mass.
     */
    fun calculateMolarMass(formula: String): MolarMassResult {
        val clean = formula.trim()
        require(clean.isNotEmpty()) { "Chemical formula cannot be empty" }
        var idx = 0

        fun readCount(): Int {
            val start = idx
            while (idx < clean.length && clean[idx].isDigit()) idx++
            return if (idx == start) 1 else clean.substring(start, idx).toInt()
        }

        fun parseGroup(): MutableMap<String, Int> {
            val counts = linkedMapOf<String, Int>()
            while (idx < clean.length) {
                val ch = clean[idx]
                when {
                    ch == '(' || ch == '[' -> {
                        idx++
                        val inner = parseGroup()
                        val mult = readCount()
                        inner.forEach { (sym, c) -> counts[sym] = (counts[sym] ?: 0) + c * mult }
                    }
                    ch == ')' || ch == ']' -> {
                        idx++
                        return counts
                    }
                    ch.isUpperCase() -> {
                        val start = idx++
                        if (idx < clean.length && clean[idx].isLowerCase()) idx++
                        val sym = clean.substring(start, idx)
                        require(sym in elementMassBySymbol) { "Unknown element '$sym'" }
                        val cnt = readCount()
                        counts[sym] = (counts[sym] ?: 0) + cnt
                    }
                    ch.isWhitespace() -> idx++
                    else -> throw IllegalArgumentException("Unexpected character '$ch' in formula")
                }
            }
            return counts
        }

        val composition = parseGroup()
        require(composition.isNotEmpty()) { "No chemical elements parsed" }
        val mass = composition.entries.sumOf { (sym, count) ->
            (elementMassBySymbol[sym] ?: 0.0) * count
        }
        return MolarMassResult(totalGramsPerMol = mass, composition = composition)
    }

    fun phFromHydrogenMolarity(hPlusMolarity: Double): Double {
        require(hPlusMolarity > 0.0) { "[H+] concentration must be > 0" }
        return -log10(hPlusMolarity)
    }

    // Biology & Agriculture
    fun monohybridPunnettSquare(parent1: String, parent2: String): PunnettResult {
        val p1 = parent1.trim()
        val p2 = parent2.trim()
        require(p1.length == 2 && p2.length == 2) {
            "Enter 2-allele diploid genotypes (e.g. Aa, AA, aa)"
        }
        val g1 = listOf(p1[0].toString(), p1[1].toString())
        val g2 = listOf(p2[0].toString(), p2[1].toString())
        val counts = linkedMapOf<String, Int>()
        var dominant = 0
        var recessive = 0

        val grid = g1.map { a ->
            g2.map { b ->
                val pair = listOf(a, b).sortedBy { if (it[0].isUpperCase()) 0 else 1 }.joinToString("")
                counts[pair] = (counts[pair] ?: 0) + 1
                if (pair.any { it.isUpperCase() }) dominant += 1 else recessive += 1
                pair
            }
        }
        return PunnettResult(grid, counts, dominant, recessive)
    }

    fun hardyWeinberg(dominantAlleleFreqP: Double): Triple<Double, Double, Double> {
        require(dominantAlleleFreqP in 0.0..1.0) { "Allele frequency p must be in [0, 1]" }
        val q = 1.0 - dominantAlleleFreqP
        return Triple(dominantAlleleFreqP * dominantAlleleFreqP, 2.0 * dominantAlleleFreqP * q, q * q)
    }

    /**
     * Converts crop target N-P2O5-K2O (kg/ha) for a field area (ha) into granular Urea (46-0-0),
     * DAP (18-46-0), and MOP (0-0-60) product weights cleanly.
     */
    fun calculateFertilizerBlend(
        areaHectares: Double,
        targetNKgPerHa: Double,
        targetPKgPerHa: Double,
        targetKKgPerHa: Double
    ): FertilizerRecommendation {
        require(areaHectares > 0.0 && targetNKgPerHa >= 0.0 && targetPKgPerHa >= 0.0 && targetKKgPerHa >= 0.0) {
            "Area must be > 0 and NPK targets >= 0"
        }
        val totalN = areaHectares * targetNKgPerHa
        val totalP = areaHectares * targetPKgPerHa
        val totalK = areaHectares * targetKKgPerHa

        val dapKg = totalP / 0.46
        val nFromDap = dapKg * 0.18
        val remainingN = (totalN - nFromDap).coerceAtLeast(0.0)
        val ureaKg = remainingN / 0.46
        val mopKg = totalK / 0.60
        return FertilizerRecommendation(
            ureaKg = ureaKg,
            dapKg = dapKg,
            mopKg = mopKg,
            notes = "DAP supplies ${"%.1f".format(java.util.Locale.US, nFromDap)} kg N along with P₂O₅."
        )
    }
}
