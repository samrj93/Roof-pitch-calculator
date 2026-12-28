package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Foundation
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.RoofMath
import com.example.model.MaterialPrices
import com.example.model.RoofGeometry
import com.example.model.TrussStyle
import com.example.model.UnderlaymentType
import com.example.model.UnitSystem
import com.example.ui.components.DraftingCard
import com.example.ui.components.MetricTile
import com.example.ui.components.NumericInputField
import com.example.ui.components.PresetChip
import com.example.ui.components.SectionHeader
import com.example.ui.components.SegmentedToggle
import com.example.ui.components.SpecRow
import com.example.ui.components.TrussElevationDiagram
import com.example.ui.theme.TabularLargeStyle
import com.example.ui.viewmodel.ApexRoofUiState
import java.util.Locale
import kotlin.math.abs

private val WASTE_PRESETS = listOf(5, 10, 15, 20)

@Composable
fun TrussScreen(
    state: ApexRoofUiState,
    onStyleChange: (TrussStyle) -> Unit,
    onGeometryChange: (RoofGeometry) -> Unit,
    onSpanChange: (String) -> Unit,
    onLengthChange: (String) -> Unit,
    onPitchChange: (String) -> Unit,
    onOverhangChange: (String) -> Unit,
    onSpacingChange: (Double) -> Unit,
    onWasteChange: (Int) -> Unit,
    onUnderlaymentChange: (UnderlaymentType) -> Unit,
    onTogglePricing: () -> Unit,
    onPriceChange: ((MaterialPrices) -> MaterialPrices) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val unit = state.unitSystem
    val precision = state.fractionPrecision
    val res = state.trussResult
    val majorUnit = if (unit == UnitSystem.IMPERIAL) "ft" else "m"
    val minorUnit = if (unit == UnitSystem.IMPERIAL) "in" else "cm"
    val pitchSuffix = if (unit == UnitSystem.IMPERIAL) ": 12" else ": 10"

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Truss Elevation CAD Preview
        TrussElevationDiagram(
            result = res,
            trussStyle = state.trussStyle,
            unitSystem = unit,
            precision = precision,
            height = 200.dp
        )

        // Hero Take-Off Metrics Card
        DraftingCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricTile(
                    label = "Trusses",
                    value = "${res.trussCount}",
                    sublabel = if (state.roofGeometry == RoofGeometry.GABLE) {
                        "${res.commonTrusses} std + 2 end"
                    } else {
                        "all hip layout"
                    },
                    modifier = Modifier.weight(1f),
                    highlight = true
                )
                MetricTile(
                    label = "Squares",
                    value = String.format(Locale.US, "%.1f", res.roofingSquares),
                    sublabel = "w/ ${state.trussWastePct}% waste",
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Bundles",
                    value = "${res.shingleBundles}",
                    sublabel = "3 / square",
                    modifier = Modifier.weight(1f)
                )
            }

            if (res.estimatedCostTotal != null) {
                Spacer(Modifier.height(12.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ESTIMATED MATERIAL COST",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "$${String.format(Locale.US, "%,.2f", res.estimatedCostTotal)}",
                            style = TabularLargeStyle.copy(fontSize = 20.sp),
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        // Building Geometry & Truss Style Card
        DraftingCard {
            SectionHeader(title = "Building & Truss Setup", icon = Icons.Rounded.Foundation)
            Spacer(Modifier.height(10.dp))

            SegmentedToggle(
                options = RoofGeometry.entries,
                selected = state.roofGeometry,
                label = { "${it.label} Roof" },
                onSelect = onGeometryChange,
                testTagPrefix = "roof_geom"
            )
            Spacer(Modifier.height(12.dp))

            Text(
                text = "TRUSS STYLE",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TrussStyle.entries.forEach { style ->
                    PresetChip(
                        label = style.label,
                        selected = state.trussStyle == style,
                        onClick = { onStyleChange(style) },
                        testTag = "truss_style_${style.name.lowercase()}"
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = state.trussStyle.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NumericInputField(
                    value = state.trussSpanInput,
                    onValueChange = onSpanChange,
                    label = "Width (Span)",
                    suffix = majorUnit,
                    modifier = Modifier.weight(1f),
                    testTag = "truss_span_input"
                )
                NumericInputField(
                    value = state.trussLengthInput,
                    onValueChange = onLengthChange,
                    label = "Building Length",
                    suffix = majorUnit,
                    modifier = Modifier.weight(1f),
                    testTag = "truss_length_input"
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NumericInputField(
                    value = state.trussPitchInput,
                    onValueChange = onPitchChange,
                    label = "Pitch",
                    suffix = pitchSuffix,
                    modifier = Modifier.weight(1f),
                    testTag = "truss_pitch_input"
                )
                NumericInputField(
                    value = state.trussOverhangInput,
                    onValueChange = onOverhangChange,
                    label = "Overhang",
                    suffix = minorUnit,
                    modifier = Modifier.weight(1f),
                    testTag = "truss_overhang_input"
                )
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SPACING (ON-CENTER)",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(16.0, 24.0).forEach { sp ->
                        val label = if (unit == UnitSystem.IMPERIAL) "${sp.toInt()}\" OC" else "${(sp * 2.54).toInt()} cm"
                        PresetChip(
                            label = label,
                            selected = abs(state.trussSpacingInches - sp) < 1.0,
                            onClick = { onSpacingChange(sp) },
                            testTag = "spacing_${sp.toInt()}"
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "WASTE FACTOR",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WASTE_PRESETS.forEach { pct ->
                        PresetChip(
                            label = "$pct%",
                            selected = state.trussWastePct == pct,
                            onClick = { onWasteChange(pct) },
                            testTag = "waste_$pct"
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            SegmentedToggle(
                options = UnderlaymentType.entries,
                selected = state.underlaymentType,
                label = { it.label },
                onSelect = onUnderlaymentChange,
                testTagPrefix = "underlayment"
            )
        }

        // Material Take-Off Breakdown Card
        DraftingCard {
            SectionHeader(title = "Material Take-Off", icon = Icons.Rounded.Inventory2)
            Spacer(Modifier.height(6.dp))

            SpecRow(
                label = "Roof Surface Area (Exact)",
                value = RoofMath.formatArea(res.totalRoofAreaSqFt, unit),
                helper = "Includes eaves & gable rake overhang"
            )
            SpecRow(
                label = "Order Area (w/ ${state.trussWastePct}% Waste)",
                value = RoofMath.formatArea(res.wasteAdjustedAreaSqFt, unit),
                emphasize = true,
                valueColor = MaterialTheme.colorScheme.primary
            )
            SpecRow(
                label = "Sheathing Panels (4'×8')",
                value = "${res.sheathingSheets} sheets",
                helper = "32 sq ft / 2.97 m² per sheet"
            )
            SpecRow(
                label = "Shingles (Architectural)",
                value = "${res.shingleBundles} bundles",
                helper = "${res.roofingSquaresOrder} roofing squares (rounded up)"
            )
            SpecRow(
                label = "Underlayment Rolls",
                value = "${res.underlaymentRolls} rolls",
                helper = state.underlaymentType.label
            )
            SpecRow(
                label = "Ridge Cap Shingles",
                value = "${res.ridgeCapBundles} bundles",
                helper = "Ridge: ${RoofMath.formatLinearRun(res.ridgeLengthFeet, unit)}" +
                    if (res.hipLengthFeet > 0.1) " • Hip: ${RoofMath.formatLinearRun(res.hipLengthFeet, unit)}" else ""
            )
            SpecRow(
                label = "Drip Edge (10 ft Sticks)",
                value = "${res.dripEdgePieces} pcs",
                helper = "Eave + rake perimeter"
            )
            SpecRow(
                label = "Starter Strip",
                value = RoofMath.formatLinearRun(res.starterStripFeet.toDouble(), unit),
                helper = "Along all eaves"
            )
            SpecRow(
                label = "Truss Top Chord Length",
                value = RoofMath.formatLength(res.topChordLengthInches, unit, precision),
                helper = "Peak height: ${RoofMath.formatLength(res.peakHeightInches, unit, precision)}"
            )
            SpecRow(
                label = "Stick Lumber Estimate (${state.trussStyle.label})",
                value = RoofMath.formatLinearRun(res.totalLumberLinearFeet, unit),
                helper = "${String.format(Locale.US, "%.1f", res.totalLinearFeetPerTruss)} LF per truss × ${res.trussCount}",
                showDivider = false
            )
        }

        // Optional Unit Cost Estimator Card
        DraftingCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { onTogglePricing() }
                    .testTag("toggle_pricing_row"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AttachMoney,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Optional Cost Estimator",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Enter your local supplier unit prices",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Icon(
                    imageVector = if (state.showPricingInputs) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (state.showPricingInputs) "Collapse pricing" else "Expand pricing",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = state.showPricingInputs) {
                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        NumericInputField(
                            value = state.prices.pricePerTruss,
                            onValueChange = { v -> onPriceChange { it.copy(pricePerTruss = v) } },
                            label = "Per Truss",
                            suffix = "$",
                            modifier = Modifier.weight(1f)
                        )
                        NumericInputField(
                            value = state.prices.pricePerSheet,
                            onValueChange = { v -> onPriceChange { it.copy(pricePerSheet = v) } },
                            label = "Sheathing / Sht",
                            suffix = "$",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        NumericInputField(
                            value = state.prices.pricePerBundle,
                            onValueChange = { v -> onPriceChange { it.copy(pricePerBundle = v) } },
                            label = "Shingle / Bdl",
                            suffix = "$",
                            modifier = Modifier.weight(1f)
                        )
                        NumericInputField(
                            value = state.prices.pricePerRoll,
                            onValueChange = { v -> onPriceChange { it.copy(pricePerRoll = v) } },
                            label = "Underlay / Roll",
                            suffix = "$",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        NumericInputField(
                            value = state.prices.pricePerRidgeBundle,
                            onValueChange = { v -> onPriceChange { it.copy(pricePerRidgeBundle = v) } },
                            label = "Ridge Cap / Bdl",
                            suffix = "$",
                            modifier = Modifier.weight(1f)
                        )
                        NumericInputField(
                            value = state.prices.pricePerDripEdge,
                            onValueChange = { v -> onPriceChange { it.copy(pricePerDripEdge = v) } },
                            label = "Drip Edge / Pc",
                            suffix = "$",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        Button(
            onClick = {
                val text = RoofMath.buildTrussShareText(
                    result = res,
                    pitchPer12 = state.trussPitchPer12,
                    trussStyle = state.trussStyle,
                    roofGeometry = state.roofGeometry,
                    wastePct = state.trussWastePct,
                    unitSystem = unit,
                    precision = precision
                )
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "Apex Roof — Truss & Material Estimate")
                    putExtra(Intent.EXTRA_TEXT, text)
                }
                context.startActivity(Intent.createChooser(sendIntent, "Share Material Estimate"))
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("share_truss_button"),
            shape = MaterialTheme.shapes.medium,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary
            )
        ) {
            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Share Material Estimate")
        }

        Spacer(Modifier.height(12.dp))
    }
}
