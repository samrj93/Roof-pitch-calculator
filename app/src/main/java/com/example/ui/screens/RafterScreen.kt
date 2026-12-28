package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Carpenter
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Warning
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
import com.example.domain.RoofMath
import com.example.model.LumberSize
import com.example.model.RafterType
import com.example.model.SpanInputMode
import com.example.model.UnitSystem
import com.example.ui.components.DraftingCard
import com.example.ui.components.MetricTile
import com.example.ui.components.NumericInputField
import com.example.ui.components.PresetChip
import com.example.ui.components.RafterCrossSectionDiagram
import com.example.ui.components.SectionHeader
import com.example.ui.components.SegmentedToggle
import com.example.ui.components.SpecRow
import com.example.ui.theme.ApexTheme
import com.example.ui.theme.TabularHeroStyle
import com.example.ui.viewmodel.ApexRoofUiState
import kotlin.math.abs

private val RAFTER_PITCH_CHIPS = listOf(4.0, 5.0, 6.0, 7.0, 8.0, 9.0, 10.0, 12.0)

@Composable
fun RafterScreen(
    state: ApexRoofUiState,
    onRafterTypeChange: (RafterType) -> Unit,
    onSpanModeChange: (SpanInputMode) -> Unit,
    onSpanChange: (String) -> Unit,
    onPitchChange: (String) -> Unit,
    onSelectPitchPreset: (Double) -> Unit,
    onOverhangChange: (String) -> Unit,
    onRidgeThicknessChange: (String) -> Unit,
    onSeatWidthChange: (String) -> Unit,
    onLumberSizeChange: (LumberSize) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val unit = state.unitSystem
    val precision = state.fractionPrecision
    val res = state.rafterResult
    val majorUnit = if (unit == UnitSystem.IMPERIAL) "ft" else "m"
    val minorUnit = if (unit == UnitSystem.IMPERIAL) "in" else "cm"
    val pitchSuffix = if (unit == UnitSystem.IMPERIAL) ": 12" else ": 10"
    val ext = ApexTheme.extended

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SegmentedToggle(
            options = RafterType.entries,
            selected = state.rafterType,
            label = { it.label },
            onSelect = onRafterTypeChange,
            testTagPrefix = "rafter_type"
        )

        // Hero Rafter Length Card + Live Scaled CAD Diagram
        RafterCrossSectionDiagram(
            result = res,
            unitSystem = unit,
            precision = precision,
            height = 216.dp
        )

        DraftingCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (state.rafterType == RafterType.COMMON) {
                            "TOTAL COMMON RAFTER LENGTH"
                        } else {
                            "TOTAL HIP / VALLEY LENGTH"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = RoofMath.formatLength(
                            if (state.rafterType == RafterType.COMMON) res.totalCommonLengthInches else res.totalHipLengthInches,
                            unit,
                            precision
                        ),
                        style = TabularHeroStyle.copy(fontSize = MaterialTheme.typography.displayMedium.fontSize),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = "STOCK: ${
                            if (state.rafterType == RafterType.COMMON) res.recommendedStockFeet else res.hipRecommendedStockFeet
                        }' ${state.rafterLumberSize.label}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricTile(
                    label = "Plumb Cut",
                    value = RoofMath.formatDegrees(
                        if (state.rafterType == RafterType.COMMON) res.plumbCutDeg else res.hipPlumbCutDeg
                    ),
                    sublabel = "saw miter",
                    modifier = Modifier.weight(1f),
                    highlight = true
                )
                MetricTile(
                    label = "Seat Cut",
                    value = RoofMath.formatDegrees(
                        if (state.rafterType == RafterType.COMMON) res.seatCutDeg else res.hipSeatCutDeg
                    ),
                    sublabel = "birdsmouth",
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Rise",
                    value = RoofMath.formatLength(res.riseToPeakInches, unit, precision),
                    sublabel = "to peak",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Inputs Card
        DraftingCard {
            SectionHeader(title = "Framing Dimensions", icon = Icons.Rounded.Carpenter)
            Spacer(Modifier.height(10.dp))

            SegmentedToggle(
                options = SpanInputMode.entries,
                selected = state.spanInputMode,
                label = { it.label },
                onSelect = onSpanModeChange,
                testTagPrefix = "span_mode"
            )
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NumericInputField(
                    value = state.rafterSpanPrimaryInput,
                    onValueChange = onSpanChange,
                    label = state.spanInputMode.label,
                    suffix = majorUnit,
                    modifier = Modifier.weight(1f),
                    testTag = "rafter_span_input"
                )
                NumericInputField(
                    value = state.rafterPitchInput,
                    onValueChange = onPitchChange,
                    label = "Pitch",
                    suffix = pitchSuffix,
                    modifier = Modifier.weight(1f),
                    testTag = "rafter_pitch_input"
                )
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RAFTER_PITCH_CHIPS.forEach { preset ->
                    val selected = abs(state.rafterPitchPer12 - preset) < 0.1
                    PresetChip(
                        label = if (unit == UnitSystem.IMPERIAL) "${preset.toInt()}/12" else String.format("%.1f/10", preset * 10 / 12).replace(".0/", "/"),
                        selected = selected,
                        onClick = { onSelectPitchPreset(preset) }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NumericInputField(
                    value = state.rafterOverhangInput,
                    onValueChange = onOverhangChange,
                    label = "Overhang",
                    suffix = minorUnit,
                    modifier = Modifier.weight(1f),
                    testTag = "rafter_overhang_input"
                )
                NumericInputField(
                    value = state.rafterRidgeThicknessInput,
                    onValueChange = onRidgeThicknessChange,
                    label = "Ridge Board",
                    suffix = minorUnit,
                    modifier = Modifier.weight(1f),
                    testTag = "rafter_ridge_input"
                )
            }

            Spacer(Modifier.height(10.dp))
            NumericInputField(
                value = state.rafterSeatWidthInput,
                onValueChange = onSeatWidthChange,
                label = "Birdsmouth Seat Width (Wall Plate)",
                suffix = minorUnit,
                testTag = "rafter_seat_input"
            )

            Spacer(Modifier.height(12.dp))
            Text(
                text = "RAFTER LUMBER SIZE",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LumberSize.entries.forEach { size ->
                    PresetChip(
                        label = size.label,
                        selected = state.rafterLumberSize == size,
                        onClick = { onLumberSizeChange(size) },
                        testTag = "lumber_${size.name.lowercase()}"
                    )
                }
            }
        }

        // Precision Cut Sheet
        DraftingCard {
            SectionHeader(title = "Common Rafter Cut Sheet", icon = Icons.Rounded.ContentCut)
            Spacer(Modifier.height(6.dp))

            SpecRow(
                label = "Total Length (Ridge to Fascia)",
                value = RoofMath.formatLength(res.totalCommonLengthInches, unit, precision),
                emphasize = true,
                valueColor = MaterialTheme.colorScheme.primary
            )
            SpecRow(
                label = "Line Length (Ridge to Wall)",
                value = RoofMath.formatLength(res.lineLengthToWallInches, unit, precision),
                helper = "Net run: ${RoofMath.formatLength(res.netRunInches, unit, precision)}"
            )
            SpecRow(
                label = "Overhang Tail (Slope)",
                value = RoofMath.formatLength(res.overhangSlopeInches, unit, precision),
                helper = "Horizontal projection: ${RoofMath.formatInchesOnly(res.overhangInches, unit, precision)}"
            )
            SpecRow(
                label = "Ridge Deduction (½ Thickness)",
                value = RoofMath.formatInchesOnly(res.ridgeDeductionSlopeInches, unit, precision),
                helper = "Horizontal offset: ${RoofMath.formatInchesOnly(res.ridgeDeductionHorizInches, unit, precision)}"
            )
            SpecRow(
                label = "Birdsmouth Heel Cut",
                value = RoofMath.formatInchesOnly(res.heelCutDepthInches, unit, precision),
                helper = "Height Above Plate (HAP): ${RoofMath.formatInchesOnly(res.heightAbovePlateInches, unit, precision)}"
            )

            // Birdsmouth 1/3 structural rule check banner
            Spacer(Modifier.height(10.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small,
                color = if (res.birdsmouthSafe) ext.slopeSafeContainer else ext.slopeCautionContainer,
                border = BorderStroke(
                    1.dp,
                    if (res.birdsmouthSafe) ext.slopeSafe.copy(alpha = 0.35f) else ext.slopeCaution.copy(alpha = 0.45f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (res.birdsmouthSafe) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = if (res.birdsmouthSafe) ext.slopeSafe else ext.slopeCaution,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (res.birdsmouthSafe) {
                            "Birdsmouth notch (${RoofMath.formatInchesOnly(res.notchPerpendicularInches, unit, precision)}) passes the 1/3 max depth rule for ${state.rafterLumberSize.label}."
                        } else {
                            "Notch (${RoofMath.formatInchesOnly(res.notchPerpendicularInches, unit, precision)}) exceeds 1/3 of ${state.rafterLumberSize.label} depth (${RoofMath.formatInchesOnly(res.maxRecommendedNotchInches, unit, precision)} max). Consider deeper lumber."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (res.birdsmouthSafe) ext.slopeSafe else ext.slopeCaution
                    )
                }
            }
        }

        // Hip / Valley Extras Card when selected
        if (state.rafterType == RafterType.HIP_VALLEY) {
            DraftingCard {
                SectionHeader(title = "Hip / Valley & Jack Specs")
                Spacer(Modifier.height(6.dp))
                SpecRow(
                    label = "Total Hip / Valley Length",
                    value = RoofMath.formatLength(res.totalHipLengthInches, unit, precision),
                    emphasize = true,
                    valueColor = MaterialTheme.colorScheme.primary
                )
                SpecRow(
                    label = "Hip Run (45° Diagonal)",
                    value = RoofMath.formatLength(res.hipRunInches, unit, precision),
                    helper = "Ridge to wall: ${RoofMath.formatLength(res.hipLineLengthToWallInches, unit, precision)}"
                )
                SpecRow(
                    label = "Hip Overhang Tail",
                    value = RoofMath.formatLength(res.hipOverhangSlopeInches, unit, precision)
                )
                SpecRow(
                    label = "Hip Plumb / Seat Cuts",
                    value = "${RoofMath.formatDegrees(res.hipPlumbCutDeg)} / ${RoofMath.formatDegrees(res.hipSeatCutDeg)}"
                )
                SpecRow(
                    label = "Double Cheek Bevel Cut",
                    value = RoofMath.formatDegrees(res.hipCheekCutDeg),
                    helper = "Saw bevel angle along top edge"
                )
                SpecRow(
                    label = "Hip Backing Drop (2×)",
                    value = RoofMath.formatInchesOnly(res.hipDropInches, unit, precision),
                    helper = "Drops hip top plane flush w/ jacks"
                )
                SpecRow(
                    label = "Jack Common Diff (16\" OC)",
                    value = RoofMath.formatInchesOnly(res.jackCommonDiff16Inches, unit, precision)
                )
                SpecRow(
                    label = "Jack Common Diff (24\" OC)",
                    value = RoofMath.formatInchesOnly(res.jackCommonDiff24Inches, unit, precision),
                    showDivider = false
                )
            }
        }

        Button(
            onClick = {
                val text = RoofMath.buildRafterShareText(
                    result = res,
                    pitchPer12 = state.rafterPitchPer12,
                    lumberSize = state.rafterLumberSize,
                    includeHip = state.rafterType == RafterType.HIP_VALLEY,
                    unitSystem = unit,
                    precision = precision
                )
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "Apex Roof — Rafter Cut Sheet")
                    putExtra(Intent.EXTRA_TEXT, text)
                }
                context.startActivity(Intent.createChooser(sendIntent, "Share Rafter Cut Sheet"))
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("share_rafter_button"),
            shape = MaterialTheme.shapes.medium,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary
            )
        ) {
            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Share Cut Sheet")
        }

        Spacer(Modifier.height(12.dp))
    }
}
