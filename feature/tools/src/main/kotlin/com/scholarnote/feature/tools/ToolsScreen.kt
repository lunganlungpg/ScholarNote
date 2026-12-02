package com.scholarnote.feature.tools

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Functions
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.scholarnote.core.designsystem.components.PaperTemplatePreview
import com.scholarnote.core.designsystem.theme.LocalScholarColors
import com.scholarnote.core.model.GraphBlockPayload
import com.scholarnote.core.model.GraphPlotType
import com.scholarnote.core.model.PaperTemplate
import com.scholarnote.core.science.domains.ScienceDomainEngine
import com.scholarnote.core.science.domains.UnitCategory
import com.scholarnote.core.science.math.LatexAstParser
import com.scholarnote.core.science.math.MathExpressionEngine
import com.scholarnote.core.science.math.MatrixEngine
import com.scholarnote.core.science.stats.ProbabilityDistributions
import com.scholarnote.core.science.stats.StatisticsEngine
import com.scholarnote.core.ui.LatexEquationView
import com.scholarnote.core.ui.ScholarSectionHeader
import com.scholarnote.core.ui.ScientificChartView

@Composable
fun ToolsRoute(
    onOpenPdfWorkspace: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val scholarColors = LocalScholarColors.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf(
        "Math & LaTeX",
        "Statistics & Plots",
        "Science & Agro",
        "PDF & Paper"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(scholarColors.deskBackground)
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
            Text(
                text = "Academic Tools",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = scholarColors.inkPrimary
            )
            Text(
                text = "100% offline scientific computation, LaTeX typesetting, statistics, graphing, and PDF annotation",
                style = MaterialTheme.typography.bodySmall,
                color = scholarColors.mutedInk
            )
        }

        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = scholarColors.paperElevated,
            edgePadding = 16.dp
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = { Text(title, maxLines = 1) },
                    icon = {
                        Icon(
                            imageVector = when (index) {
                                0 -> Icons.Outlined.Functions
                                1 -> Icons.Outlined.Insights
                                2 -> Icons.Outlined.Science
                                else -> Icons.Outlined.PictureAsPdf
                            },
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                )
            }
        }

        when (selectedTab) {
            0 -> MathAndLatexWorkspace()
            1 -> StatisticsAndPlotWorkspace()
            2 -> ScienceAndAgronomyWorkspace()
            else -> PdfAndTemplatesWorkspace(onOpenPdfWorkspace = onOpenPdfWorkspace)
        }
    }
}

@Composable
private fun MathAndLatexWorkspace() {
    val scholarColors = LocalScholarColors.current
    var exprInput by rememberSaveable { mutableStateOf("2*sin(x) + 0.25*x^2") }
    var xValueInput by rememberSaveable { mutableStateOf("1.5") }
    var integralLower by rememberSaveable { mutableStateOf("0") }
    var integralUpper by rememberSaveable { mutableStateOf("3.14159") }

    var matrixAInput by rememberSaveable { mutableStateOf("2, 1\n5, 3") }
    var matrixBInput by rememberSaveable { mutableStateOf("1, 0\n4, 2") }

    var latexInput by rememberSaveable {
        mutableStateOf("x = \\frac{-b \\pm \\sqrt{b^{2} - 4ac}}{2a}")
    }

    val xVal = xValueInput.toDoubleOrNull() ?: 0.0
    val evalSummary = remember(exprInput, xValueInput, integralLower, integralUpper) {
        runCatching {
            val value = MathExpressionEngine.evaluate(exprInput, mapOf("x" to xVal)).formatted
            val deriv = MathExpressionEngine.formatNumber(
                MathExpressionEngine.differentiateNumeric(exprInput, "x", xVal)
            )
            val a = integralLower.toDoubleOrNull() ?: 0.0
            val b = integralUpper.toDoubleOrNull() ?: 1.0
            val integral = MathExpressionEngine.formatNumber(
                MathExpressionEngine.integrateSimpson(exprInput, "x", a, b)
            )
            "f($xVal) = $value   •   f'($xVal) = $deriv   •   ∫[$a, $b] = $integral"
        }.getOrElse { err -> "Expression error: ${err.message}" }
    }

    val matrixSummary = remember(matrixAInput, matrixBInput) {
        runCatching {
            val a = MatrixEngine.parse(matrixAInput)
            val detStr = if (a.rows == a.cols) MathExpressionEngine.formatNumber(MatrixEngine.determinant(a)) else "N/A"
            val invStr = if (a.rows == a.cols) {
                runCatching { MatrixEngine.inverse(a).format() }.getOrElse { "Singular (det=0)" }
            } else {
                "Non-square"
            }
            val prodStr = runCatching {
                val b = MatrixEngine.parse(matrixBInput)
                MatrixEngine.multiply(a, b).format()
            }.getOrElse { err -> err.message ?: "Incompatible B" }
            Triple("det(A) = $detStr", invStr, prodStr)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            ToolCard(title = "Symbolic & Numerical Calculus") {
                OutlinedTextField(
                    value = exprInput,
                    onValueChange = { exprInput = it },
                    label = { Text("Expression f(x)") },
                    textStyle = TextStyle(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = xValueInput,
                        onValueChange = { xValueInput = it },
                        label = { Text("x value") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = integralLower,
                        onValueChange = { integralLower = it },
                        label = { Text("∫ Lower a") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = integralUpper,
                        onValueChange = { integralUpper = it },
                        label = { Text("∫ Upper b") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(
                    text = evalSummary,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                ScientificChartView(
                    payload = GraphBlockPayload(
                        title = "Live Curve Plot",
                        plotType = GraphPlotType.FUNCTION_CURVE,
                        expression = exprInput,
                        xMin = -6.0,
                        xMax = 6.0
                    ),
                    inkColor = scholarColors.inkPrimary,
                    mutedColor = scholarColors.mutedInk
                )
            }
        }

        item {
            ToolCard(title = "Visual LaTeX Equation Studio & Symbol Keyboard") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = scholarColors.deskBackground,
                    border = BorderStroke(1.dp, scholarColors.paperBorder)
                ) {
                    LatexEquationView(
                        latex = latexInput,
                        inkColor = scholarColors.inkPrimary,
                        fontSizeSp = 21f,
                        modifier = Modifier.padding(14.dp)
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(LatexAstParser.symbolKeyboard) { sym ->
                        AssistChip(
                            onClick = { latexInput += sym.latexInsert },
                            label = { Text(sym.display) }
                        )
                    }
                }
                OutlinedTextField(
                    value = latexInput,
                    onValueChange = { latexInput = it },
                    label = { Text("LaTeX Source") },
                    textStyle = TextStyle(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Academic Formula Presets",
                    style = MaterialTheme.typography.labelLarge,
                    color = scholarColors.inkPrimary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(LatexAstParser.academicTemplates) { tpl ->
                        FilterChip(
                            selected = latexInput == tpl.latex,
                            onClick = { latexInput = tpl.latex },
                            label = { Text(tpl.title) }
                        )
                    }
                }
            }
        }

        item {
            ToolCard(title = "Matrix & Linear Algebra Calculator") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = matrixAInput,
                        onValueChange = { matrixAInput = it },
                        label = { Text("Matrix A (rows by newline or ;)") },
                        textStyle = TextStyle(fontFamily = FontFamily.Monospace),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = matrixBInput,
                        onValueChange = { matrixBInput = it },
                        label = { Text("Matrix B") },
                        textStyle = TextStyle(fontFamily = FontFamily.Monospace),
                        modifier = Modifier.weight(1f)
                    )
                }
                matrixSummary.onSuccess { (det, inv, prod) ->
                    Text(det, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Text("A⁻¹:\n$inv", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                    Text("A × B:\n$prod", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                }.onFailure {
                    Text(it.message ?: "Invalid matrix", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun StatisticsAndPlotWorkspace() {
    val scholarColors = LocalScholarColors.current
    var seriesAInput by rememberSaveable { mutableStateOf("12.4, 14.1, 13.8, 15.2, 16.0, 14.9") }
    var seriesBInput by rememberSaveable { mutableStateOf("9.8, 10.5, 11.2, 10.9, 12.1, 11.4") }
    var zInput by rememberSaveable { mutableStateOf("1.96") }
    var dfInput by rememberSaveable { mutableStateOf("10") }

    val statsSummary = remember(seriesAInput, seriesBInput) {
        runCatching {
            val a = StatisticsEngine.parseNumericSeries(seriesAInput)
            val b = StatisticsEngine.parseNumericSeries(seriesBInput)
            val desc = StatisticsEngine.describe(a)
            val tRes = if (a.size >= 2 && b.size >= 2) StatisticsEngine.welchTTest(a, b) else null
            val reg = if (a.size == b.size && a.size >= 3) StatisticsEngine.linearRegression(b, a) else null
            val anova = if (a.isNotEmpty() && b.isNotEmpty()) StatisticsEngine.oneWayAnova(listOf(a, b)) else null
            Triple(desc, tRes, Pair(reg, anova))
        }
    }

    val distReadout = remember(zInput, dfInput) {
        val x = zInput.toDoubleOrNull() ?: 1.96
        val df = (dfInput.toDoubleOrNull() ?: 10.0).coerceAtLeast(1.0)
        val normCdf = ProbabilityDistributions.normalCdf(x)
        val tP = ProbabilityDistributions.studentTTwoTailedP(x, df)
        val chiP = if (x >= 0) ProbabilityDistributions.chiSquarePValue(x, df) else 1.0
        "Normal Φ($x) = ${MathExpressionEngine.formatNumber(normCdf)}  •  t two-tailed p(df=$df) = ${
            MathExpressionEngine.formatNumber(tP)
        }  •  χ² p = ${MathExpressionEngine.formatNumber(chiP)}"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            ToolCard(title = "Descriptive & Inferential Statistics") {
                OutlinedTextField(
                    value = seriesAInput,
                    onValueChange = { seriesAInput = it },
                    label = { Text("Sample / Treatment Series A (comma-separated)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = seriesBInput,
                    onValueChange = { seriesBInput = it },
                    label = { Text("Sample / Control or X Series B") },
                    modifier = Modifier.fillMaxWidth()
                )

                statsSummary.onSuccess { (desc, tRes, regAnova) ->
                    val fmt = MathExpressionEngine::formatNumber
                    Text(
                        text = "n=${desc.count} • Mean=${fmt(desc.mean)} • Median=${fmt(desc.median)} • s=${fmt(desc.sampleStdDev)} • SEM=${fmt(desc.sem)} • IQR=${fmt(desc.iqr)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = scholarColors.inkPrimary
                    )
                    tRes?.let {
                        Text(
                            text = "Welch t-test: t=${fmt(it.tStatistic)}, df=${fmt(it.degreesOfFreedom)}, p=${fmt(it.pValueTwoTailed)}, Cohen d=${fmt(it.cohensD)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    regAnova.second?.let { anova ->
                        Text(
                            text = "One-Way ANOVA: F(${anova.dfBetween}, ${anova.dfWithin})=${fmt(anova.fStatistic)}, p=${fmt(anova.pValue)}, η²=${fmt(anova.etaSquared)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = scholarColors.mutedInk
                        )
                    }
                    val aVals = StatisticsEngine.parseNumericSeries(seriesAInput)
                    val bVals = StatisticsEngine.parseNumericSeries(seriesBInput)
                    if (aVals.size == bVals.size && aVals.size >= 3) {
                        ScientificChartView(
                            payload = GraphBlockPayload(
                                title = "OLS Regression (A vs B)",
                                plotType = GraphPlotType.SCATTER_REGRESSION,
                                seriesX = bVals,
                                seriesY = aVals
                            ),
                            inkColor = scholarColors.inkPrimary,
                            mutedColor = scholarColors.mutedInk
                        )
                    }
                }.onFailure { err ->
                    Text(err.message ?: "Enter numeric data", color = MaterialTheme.colorScheme.error)
                }
            }
        }

        item {
            ToolCard(title = "Probability Distribution Explorer (Z, t, χ²)") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = zInput,
                        onValueChange = { zInput = it },
                        label = { Text("Statistic (z / t / χ²)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = dfInput,
                        onValueChange = { dfInput = it },
                        label = { Text("Degrees of freedom (df)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(
                    text = distReadout,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun ScienceAndAgronomyWorkspace() {
    val scholarColors = LocalScholarColors.current
    var category by rememberSaveable { mutableStateOf(UnitCategory.AREA) }
    val unitsInCat = remember(category) { ScienceDomainEngine.units.filter { it.category == category } }
    var fromSymbol by remember(category) { mutableStateOf(unitsInCat.first().symbol) }
    var toSymbol by remember(category) { mutableStateOf(unitsInCat.getOrElse(1) { unitsInCat.first() }.symbol) }
    var unitAmount by rememberSaveable { mutableStateOf("2.5") }

    var formulaInput by rememberSaveable { mutableStateOf("H2SO4") }
    var parent1 by rememberSaveable { mutableStateOf("Aa") }
    var parent2 by rememberSaveable { mutableStateOf("Aa") }
    var areaHa by rememberSaveable { mutableStateOf("2.0") }
    var nTarget by rememberSaveable { mutableStateOf("120") }
    var pTarget by rememberSaveable { mutableStateOf("60") }
    var kTarget by rememberSaveable { mutableStateOf("40") }

    var v0Input by rememberSaveable { mutableStateOf("25") }
    var angleInput by rememberSaveable { mutableStateOf("45") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            ToolCard(title = "SI Unit & Agronomy Converter") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(UnitCategory.entries) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = unitAmount,
                    onValueChange = { unitAmount = it },
                    label = { Text("Input value") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(unitsInCat) { u ->
                            FilterChip(
                                selected = fromSymbol == u.symbol,
                                onClick = { fromSymbol = u.symbol },
                                label = { Text(u.symbol) }
                            )
                        }
                    }
                    Text("→", modifier = Modifier.align(Alignment.CenterVertically))
                    LazyRow(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(unitsInCat) { u ->
                            FilterChip(
                                selected = toSymbol == u.symbol,
                                onClick = { toSymbol = u.symbol },
                                label = { Text(u.symbol) }
                            )
                        }
                    }
                }
                val converted = runCatching {
                    val v = unitAmount.toDoubleOrNull() ?: 0.0
                    val res = ScienceDomainEngine.convertUnit(v, fromSymbol, toSymbol)
                    "$v $fromSymbol = ${MathExpressionEngine.formatNumber(res)} $toSymbol"
                }.getOrElse { it.message ?: "Conversion error" }
                Text(converted, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            }
        }

        item {
            ToolCard(title = "Chemistry Molar Mass & Elements") {
                OutlinedTextField(
                    value = formulaInput,
                    onValueChange = { formulaInput = it },
                    label = { Text("Chemical formula (e.g. H2SO4, Ca(OH)2, C6H12O6)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                val massSummary = runCatching {
                    val res = ScienceDomainEngine.calculateMolarMass(formulaInput)
                    val breakdown = res.composition.entries.joinToString(", ") { "${it.key}:${it.value}" }
                    "Molar Mass = ${MathExpressionEngine.formatNumber(res.totalGramsPerMol)} g/mol  ($breakdown)"
                }.getOrElse { it.message ?: "Invalid formula" }
                Text(massSummary, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ScienceDomainEngine.periodicTable.take(18)) { el ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = scholarColors.deskBackground,
                            border = BorderStroke(1.dp, scholarColors.paperBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("${el.atomicNumber}", style = MaterialTheme.typography.labelSmall, color = scholarColors.mutedInk)
                                Text(el.symbol, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("${el.atomicMass}", style = MaterialTheme.typography.labelSmall, color = scholarColors.mutedInk)
                            }
                        }
                    }
                }
            }
        }

        item {
            ToolCard(title = "Biology Genetics & Physics Mechanics") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = parent1,
                        onValueChange = { parent1 = it.take(2) },
                        label = { Text("Parent 1 (Aa)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = parent2,
                        onValueChange = { parent2 = it.take(2) },
                        label = { Text("Parent 2 (Aa)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                val punnettStr = runCatching {
                    val p = ScienceDomainEngine.monohybridPunnettSquare(parent1, parent2)
                    val gStr = p.genotypeCounts.entries.joinToString("  ") { "${it.key}:${it.value}" }
                    "Offspring: $gStr  •  Phenotype ratio ${p.dominantRatio}:${p.recessiveRatio}"
                }.getOrElse { it.message ?: "" }
                Text(punnettStr, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)

                HorizontalDivider()
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = v0Input,
                        onValueChange = { v0Input = it },
                        label = { Text("Projectile v₀ (m/s)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = angleInput,
                        onValueChange = { angleInput = it },
                        label = { Text("Angle (°)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                val projStr = runCatching {
                    val v0 = v0Input.toDoubleOrNull() ?: 25.0
                    val deg = angleInput.toDoubleOrNull() ?: 45.0
                    val (r, h, t) = ScienceDomainEngine.projectileMotion(v0, deg)
                    val fmt = MathExpressionEngine::formatNumber
                    "Range = ${fmt(r)} m  •  Max Height = ${fmt(h)} m  •  Time = ${fmt(t)} s"
                }.getOrElse { it.message ?: "" }
                Text(projStr, style = MaterialTheme.typography.bodySmall, color = scholarColors.mutedInk)
            }
        }

        item {
            ToolCard(title = "Agriculture Agronomy NPK Fertilizer Planner") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = areaHa,
                        onValueChange = { areaHa = it },
                        label = { Text("Area (ha)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = nTarget,
                        onValueChange = { nTarget = it },
                        label = { Text("N kg/ha") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = pTarget,
                        onValueChange = { pTarget = it },
                        label = { Text("P₂O₅ kg/ha") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = kTarget,
                        onValueChange = { kTarget = it },
                        label = { Text("K₂O kg/ha") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                val fertSummary = runCatching {
                    val rec = ScienceDomainEngine.calculateFertilizerBlend(
                        areaHectares = areaHa.toDoubleOrNull() ?: 1.0,
                        targetNKgPerHa = nTarget.toDoubleOrNull() ?: 0.0,
                        targetPKgPerHa = pTarget.toDoubleOrNull() ?: 0.0,
                        targetKKgPerHa = kTarget.toDoubleOrNull() ?: 0.0
                    )
                    val fmt = MathExpressionEngine::formatNumber
                    "Urea (46-0-0): ${fmt(rec.ureaKg)} kg  •  DAP (18-46-0): ${fmt(rec.dapKg)} kg  •  MOP (0-0-60): ${fmt(rec.mopKg)} kg\n${rec.notes}"
                }.getOrElse { it.message ?: "" }
                Text(fertSummary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun PdfAndTemplatesWorkspace(onOpenPdfWorkspace: () -> Unit) {
    val scholarColors = LocalScholarColors.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            ToolCard(title = "PDF Research Reader & Stylus Annotation") {
                Text(
                    text = "Open academic PDFs offline using Android PdfRenderer, highlight & draw vector stylus ink per page, bookmark key figures, and export annotated PDF bundles.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scholarColors.mutedInk
                )
                Button(onClick = onOpenPdfWorkspace) {
                    Icon(Icons.Outlined.PictureAsPdf, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Open PDF Research Workspace")
                }
            }
        }

        item {
            ScholarSectionHeader(
                title = "Paper Template Catalog (Active)",
                subtitle = "Available inside every Notebook and Page Editor"
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(PaperTemplate.entries) { template ->
                    Surface(
                        modifier = Modifier.width(136.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = scholarColors.paperElevated,
                        border = BorderStroke(1.dp, scholarColors.paperBorder)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            PaperTemplatePreview(
                                template = template,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(92.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = template.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = scholarColors.inkPrimary
                            )
                            Text(
                                text = template.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = scholarColors.mutedInk
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolCard(
    title: String,
    content: @Composable () -> Unit
) {
    val scholarColors = LocalScholarColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = scholarColors.paperElevated,
        border = BorderStroke(1.dp, scholarColors.paperBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = scholarColors.inkPrimary
            )
            content()
        }
    }
}
