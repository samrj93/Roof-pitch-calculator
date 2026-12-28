package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Architecture
import androidx.compose.material.icons.rounded.CenterFocusWeak
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.domain.RoofMath
import com.example.model.PitchMode
import com.example.model.PitchResult
import com.example.model.SensorEdge
import com.example.model.UnitSystem
import com.example.ui.components.DraftingCard
import com.example.ui.components.MetricTile
import com.example.ui.components.NumericInputField
import com.example.ui.components.PitchProtractorDiagram
import com.example.ui.components.PresetChip
import com.example.ui.components.SectionHeader
import com.example.ui.components.SegmentedToggle
import com.example.ui.components.SlopeBadge
import com.example.ui.components.SpecRow
import com.example.ui.theme.TabularHeroStyle
import com.example.ui.viewmodel.ApexRoofUiState
import java.util.Locale
import kotlin.math.abs

private val COMMON_PITCH_PRESETS = listOf(2.0, 3.0, 4.0, 5.0, 6.0, 7.0, 8.0, 9.0, 10.0, 12.0, 14.0, 16.0)

@Composable
fun PitchScreen(
    state: ApexRoofUiState,
    onModeChange: (PitchMode) -> Unit,
    onEdgeChange: (SensorEdge) -> Unit,
    onToggleHold: () -> Unit,
    onZero: () -> Unit,
    onClearZero: () -> Unit,
    onStartSensor: () -> Unit,
    onStopSensor: () -> Unit,
    onRiseChange: (String) -> Unit,
    onRunChange: (String) -> Unit,
    onDegreesChange: (String) -> Unit,
    onGradeChange: (String) -> Unit,
    onSelectPreset: (Double) -> Unit,
    onApplyPitch: (Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current

    DisposableEffect(lifecycleOwner, state.pitchMode) {
        if (state.pitchMode == PitchMode.SENSOR) {
            onStartSensor()
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> if (state.pitchMode == PitchMode.SENSOR) onStartSensor()
                Lifecycle.Event.ON_PAUSE -> onStopSensor()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            onStopSensor()
        }
    }

    val unit = state.unitSystem
    val activePitch: PitchResult = if (state.pitchMode == PitchMode.SENSOR) {
        state.activeSensorPitch
    } else {
        state.manualPitch
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SegmentedToggle(
            options = PitchMode.entries,
            selected = state.pitchMode,
            label = { it.label },
            onSelect = onModeChange,
            testTagPrefix = "pitch_mode"
        )

        AnimatedContent(
            targetState = state.pitchMode,
            label = "pitch_mode_content"
        ) { mode ->
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                if (mode == PitchMode.SENSOR) {
                    if (!state.sensorReading.isAvailable) {
                        SensorUnavailableCard(onSwitchToCalculate = { onModeChange(PitchMode.CALCULATE) })
                    } else {
                        LiveSensorHeroCard(
                            state = state,
                            pitch = activePitch,
                            onEdgeChange = onEdgeChange,
                            onToggleHold = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onToggleHold()
                            },
                            onZero = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onZero()
                            },
                            onClearZero = onClearZero
                        )
                    }
                } else {
                    ManualPitchInputCard(
                        state = state,
                        onRiseChange = onRiseChange,
                        onRunChange = onRunChange,
                        onDegreesChange = onDegreesChange,
                        onGradeChange = onGradeChange,
                        onSelectPreset = onSelectPreset
                    )
                }
            }
        }

        // Technical Slope Readout Card (shown for both Sensor & Calculate)
        DraftingCard {
            SectionHeader(
                title = "Slope Breakdown",
                icon = Icons.Rounded.Architecture,
                trailing = { SlopeBadge(category = activePitch.category) }
            )
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricTile(
                    label = "Angle",
                    value = RoofMath.formatDegrees(activePitch.degrees),
                    sublabel = "from level",
                    modifier = Modifier.weight(1f),
                    highlight = true
                )
                MetricTile(
                    label = "Grade",
                    value = String.format(Locale.US, "%.1f%%", activePitch.gradePercent),
                    sublabel = "rise ÷ run",
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Factor",
                    value = String.format(Locale.US, "%.3f", activePitch.slopeFactor),
                    sublabel = "multiplier",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(12.dp))
            SpecRow(
                label = if (unit == UnitSystem.IMPERIAL) "Pitch Ratio (US)" else "Pitch Ratio (Metric)",
                value = RoofMath.formatPitchRatio(activePitch.pitchPer12, unit),
                helper = if (unit == UnitSystem.IMPERIAL) {
                    "Metric equivalent: ${String.format(Locale.US, "%.1f : 10", activePitch.pitchPer10)}"
                } else {
                    "Imperial equivalent: ${String.format(Locale.US, "%.1f : 12", activePitch.pitchPer12)}"
                }
            )
            SpecRow(
                label = "Plumb Cut (Saw Miter)",
                value = RoofMath.formatDegrees(activePitch.plumbCutDeg),
                helper = "Speed square angle off perpendicular"
            )
            SpecRow(
                label = "Level / Seat Cut",
                value = RoofMath.formatDegrees(activePitch.seatCutDeg),
                helper = "Complementary birdsmouth angle"
            )
            SpecRow(
                label = "Slope Guidance",
                value = activePitch.category.label,
                helper = activePitch.category.recommendation,
                showDivider = false
            )
        }

        // Handoff action button straight to Rafter & Truss calculators
        Button(
            onClick = { onApplyPitch(activePitch.pitchPer12) },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("apply_pitch_button"),
            shape = MaterialTheme.shapes.medium,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary
            )
        ) {
            Text(
                text = "Use ${RoofMath.formatPitchRatio(activePitch.pitchPer12, unit)} in Rafter & Truss",
                style = MaterialTheme.typography.labelLarge
            )
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun LiveSensorHeroCard(
    state: ApexRoofUiState,
    pitch: PitchResult,
    onEdgeChange: (SensorEdge) -> Unit,
    onToggleHold: () -> Unit,
    onZero: () -> Unit,
    onClearZero: () -> Unit
) {
    val unit = state.unitSystem
    val runDenom = if (unit == UnitSystem.IMPERIAL) "12" else "10"
    val riseFormatted = String.format(
        Locale.US,
        "%.1f",
        if (unit == UnitSystem.IMPERIAL) pitch.pitchPer12 else pitch.pitchPer10
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PitchProtractorDiagram(
            signedAngleDegrees = state.activeSensorSignedAngleDeg,
            riseLabel = riseFormatted,
            runLabel = runDenom,
            isLevelLocked = state.isSensorHeld,
            height = 204.dp
        )

        DraftingCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (state.isSensorHeld) "HOLDING READING" else "LIVE ROOF PITCH",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (state.isSensorHeld) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    Text(
                        text = RoofMath.formatPitchRatio(pitch.pitchPer12, unit),
                        style = TabularHeroStyle,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = RoofMath.formatDegrees(pitch.degrees),
                        style = TabularHeroStyle.copy(
                            fontSize = MaterialTheme.typography.headlineLarge.fontSize,
                            lineHeight = MaterialTheme.typography.headlineLarge.lineHeight
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (abs(state.zeroOffsetDeg) > 0.05) {
                        Text(
                            text = "Zeroed (${String.format(Locale.US, "%+.1f°", -state.zeroOffsetDeg)})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = state.sensorEdge.hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(12.dp))
            SegmentedToggle(
                options = SensorEdge.entries,
                selected = state.sensorEdge,
                label = { it.label },
                onSelect = onEdgeChange,
                testTagPrefix = "sensor_edge"
            )

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onToggleHold,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("sensor_hold_button"),
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (state.isSensorHeld) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        },
                        contentColor = if (state.isSensorHeld) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        }
                    )
                ) {
                    Icon(
                        imageVector = if (state.isSensorHeld) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (state.isSensorHeld) "Resume Live" else "Hold Reading")
                }

                OutlinedButton(
                    onClick = if (abs(state.zeroOffsetDeg) > 0.05) onClearZero else onZero,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("sensor_zero_button"),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CenterFocusWeak,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (abs(state.zeroOffsetDeg) > 0.05) "Clear Zero" else "Set Zero")
                }
            }
        }
    }
}

@Composable
private fun ManualPitchInputCard(
    state: ApexRoofUiState,
    onRiseChange: (String) -> Unit,
    onRunChange: (String) -> Unit,
    onDegreesChange: (String) -> Unit,
    onGradeChange: (String) -> Unit,
    onSelectPreset: (Double) -> Unit
) {
    val unit = state.unitSystem
    val runLabel = if (unit == UnitSystem.IMPERIAL) "in" else "cm"

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PitchProtractorDiagram(
            signedAngleDegrees = state.manualPitch.degrees,
            riseLabel = state.pitchRiseInput.ifBlank { "0" },
            runLabel = state.pitchRunInput.ifBlank { if (unit == UnitSystem.IMPERIAL) "12" else "10" },
            isLevelLocked = false,
            height = 176.dp
        )

        DraftingCard {
            SectionHeader(title = "Quick Common Pitches", icon = Icons.Rounded.Tune)
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                COMMON_PITCH_PRESETS.forEach { preset ->
                    val selected = abs(state.manualPitch.pitchPer12 - preset) < 0.08
                    val label = if (unit == UnitSystem.IMPERIAL) {
                        "${preset.toInt()}/12"
                    } else {
                        String.format(Locale.US, "%.1f/10", preset * 10.0 / 12.0).replace(".0/", "/")
                    }
                    PresetChip(
                        label = label,
                        selected = selected,
                        onClick = { onSelectPreset(preset) },
                        testTag = "pitch_preset_${preset.toInt()}"
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            SectionHeader(title = "Enter Any Two Values")
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NumericInputField(
                    value = state.pitchRiseInput,
                    onValueChange = onRiseChange,
                    label = "Rise",
                    suffix = runLabel,
                    modifier = Modifier.weight(1f),
                    testTag = "pitch_rise_input"
                )
                NumericInputField(
                    value = state.pitchRunInput,
                    onValueChange = onRunChange,
                    label = "Run",
                    suffix = runLabel,
                    modifier = Modifier.weight(1f),
                    testTag = "pitch_run_input"
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NumericInputField(
                    value = state.pitchDegreesInput,
                    onValueChange = onDegreesChange,
                    label = "Angle",
                    suffix = "°",
                    modifier = Modifier.weight(1f),
                    testTag = "pitch_degrees_input"
                )
                NumericInputField(
                    value = state.pitchGradeInput,
                    onValueChange = onGradeChange,
                    label = "Grade",
                    suffix = "%",
                    modifier = Modifier.weight(1f),
                    testTag = "pitch_grade_input"
                )
            }
        }
    }
}

@Composable
private fun SensorUnavailableCard(onSwitchToCalculate: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Sensors,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Tilt sensor unavailable",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = "This device does not expose a gravity or accelerometer sensor. Switch to Calculate to measure pitch from rise, run, or angle.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onSwitchToCalculate,
                modifier = Modifier.heightIn(min = 48.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Open Pitch Calculator")
            }
        }
    }
}
