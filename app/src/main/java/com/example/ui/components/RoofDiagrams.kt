package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.RoofMath
import com.example.model.FractionPrecision
import com.example.model.RafterResult
import com.example.model.TrussResult
import com.example.model.TrussStyle
import com.example.model.UnitSystem
import com.example.ui.theme.ApexTheme
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private fun DrawScope.drawBlueprintGrid(gridColor: Color, stepPx: Float) {
    var x = stepPx
    while (x < size.width) {
        drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
        x += stepPx
    }
    var y = stepPx
    while (y < size.height) {
        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
        y += stepPx
    }
}

private fun makeLabelPaint(color: Color, textSizePx: Float, bold: Boolean = false, align: Paint.Align = Paint.Align.CENTER): Paint {
    return Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color.toArgb()
        textSize = textSizePx
        typeface = if (bold) Typeface.MONOSPACE.let { Typeface.create(it, Typeface.BOLD) } else Typeface.MONOSPACE
        textAlign = align
    }
}

/**
 * Interactive CAD Protractor & Slope Triangle diagram for the Pitch screen.
 */
@Composable
fun PitchProtractorDiagram(
    signedAngleDegrees: Double,
    riseLabel: String,
    runLabel: String,
    isLevelLocked: Boolean,
    modifier: Modifier = Modifier,
    height: Dp = 200.dp
) {
    val ext = ApexTheme.extended
    val isNearlyLevel = abs(signedAngleDegrees) < 0.6

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = ext.blueprintBg,
        border = BorderStroke(1.dp, if (isLevelLocked) ext.blueprintAccent else MaterialTheme.colorScheme.outlineVariant)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
        ) {
            drawBlueprintGrid(ext.blueprintGrid, stepPx = 22.dp.toPx())

            val cx = size.width * 0.5f
            val baseY = size.height * 0.78f
            val radius = min(size.width * 0.36f, size.height * 0.58f)

            // Horizontal reference baseline
            val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
            drawLine(
                color = ext.blueprintDim,
                start = Offset(cx - radius * 1.18f, baseY),
                end = Offset(cx + radius * 1.18f, baseY),
                strokeWidth = 2f,
                pathEffect = dash
            )

            // Semicircle protractor arc
            drawArc(
                color = ext.blueprintLine.copy(alpha = 0.25f),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(cx - radius, baseY - radius),
                size = Size(radius * 2f, radius * 2f),
                style = Stroke(width = 3f)
            )

            // Tick marks every 15 degrees
            val tickPaint = makeLabelPaint(ext.blueprintDim, 10.dp.toPx())
            for (deg in 0..180 step 15) {
                val rad = Math.toRadians(deg.toDouble())
                val cosA = cos(rad).toFloat()
                val sinA = sin(rad).toFloat()
                val innerR = if (deg % 45 == 0) radius * 0.86f else radius * 0.92f
                drawLine(
                    color = ext.blueprintLine.copy(alpha = if (deg % 45 == 0) 0.7f else 0.35f),
                    start = Offset(cx + cosA * innerR, baseY - sinA * innerR),
                    end = Offset(cx + cosA * radius, baseY - sinA * radius),
                    strokeWidth = if (deg % 45 == 0) 3f else 2f
                )
                if (deg == 0 || deg == 45 || deg == 90 || deg == 135 || deg == 180) {
                    val labelDeg = when (deg) {
                        0, 180 -> "0°"
                        45, 135 -> "45°"
                        else -> "90°"
                    }
                    val lx = cx + cosA * (radius * 1.12f)
                    val ly = baseY - sinA * (radius * 1.10f) + 4.dp.toPx()
                    drawContext.canvas.nativeCanvas.drawText(labelDeg, lx, ly, tickPaint)
                }
            }

            // Slope triangle fill based on active signed angle
            val clampedDeg = signedAngleDegrees.coerceIn(-75.0, 75.0)
            val rad = Math.toRadians(abs(clampedDeg))
            val dir = if (clampedDeg >= 0) 1f else -1f
            val tipX = cx + dir * (cos(rad) * radius).toFloat()
            val tipY = baseY - (sin(rad) * radius).toFloat()
            val projX = cx + dir * (cos(rad) * radius).toFloat()

            val accentColor = when {
                isNearlyLevel -> ext.slopeSafe
                else -> ext.blueprintAccent
            }

            val triPath = Path().apply {
                moveTo(cx, baseY)
                lineTo(projX, baseY)
                lineTo(tipX, tipY)
                close()
            }
            drawPath(triPath, color = accentColor.copy(alpha = 0.14f))

            // Vertical rise indicator
            drawLine(
                color = ext.blueprintLine.copy(alpha = 0.7f),
                start = Offset(projX, baseY),
                end = Offset(tipX, tipY),
                strokeWidth = 3f,
                pathEffect = dash
            )

            // Main inclinometer beam passing through center
            val beamHalf = radius * 1.04f
            val bdx = (cos(Math.toRadians(clampedDeg)) * beamHalf).toFloat()
            val bdy = (sin(Math.toRadians(clampedDeg)) * beamHalf).toFloat()
            drawLine(
                color = accentColor,
                start = Offset(cx - bdx, baseY + bdy),
                end = Offset(cx + bdx, baseY - bdy),
                strokeWidth = 7.dp.toPx(),
                cap = StrokeCap.Round
            )
            // Center pivot pin
            drawCircle(color = ext.blueprintLine, radius = 6.dp.toPx(), center = Offset(cx, baseY))
            drawCircle(color = ext.blueprintBg, radius = 2.5.dp.toPx(), center = Offset(cx, baseY))

            // Mini spirit vial bar along bottom
            val vialW = min(size.width * 0.52f, 200.dp.toPx())
            val vialH = 12.dp.toPx()
            val vialLeft = cx - vialW / 2f
            val vialTop = size.height * 0.87f
            drawRoundRect(
                color = ext.blueprintLine.copy(alpha = 0.12f),
                topLeft = Offset(vialLeft, vialTop),
                size = Size(vialW, vialH),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(vialH / 2f, vialH / 2f)
            )
            val bubbleRatio = (clampedDeg / 45.0).coerceIn(-1.0, 1.0).toFloat()
            val bubbleX = cx + bubbleRatio * (vialW * 0.4f)
            drawCircle(
                color = accentColor,
                radius = vialH * 0.36f,
                center = Offset(bubbleX, vialTop + vialH / 2f)
            )
            // Center hairlines on vial
            drawLine(ext.blueprintLine.copy(alpha = 0.55f), Offset(cx - 8.dp.toPx(), vialTop), Offset(cx - 8.dp.toPx(), vialTop + vialH), 2f)
            drawLine(ext.blueprintLine.copy(alpha = 0.55f), Offset(cx + 8.dp.toPx(), vialTop), Offset(cx + 8.dp.toPx(), vialTop + vialH), 2f)

            // Rise & Run callouts
            val dimPaint = makeLabelPaint(ext.blueprintLine, 11.dp.toPx(), bold = true)
            val riseY = (baseY + tipY) / 2f
            if (abs(baseY - tipY) > 18.dp.toPx()) {
                drawContext.canvas.nativeCanvas.drawText(
                    riseLabel,
                    projX + dir * 24.dp.toPx(),
                    riseY + 4.dp.toPx(),
                    dimPaint
                )
            }
            drawContext.canvas.nativeCanvas.drawText(
                runLabel,
                (cx + projX) / 2f,
                baseY + 15.dp.toPx(),
                dimPaint
            )
        }
    }
}

/**
 * Scaled CAD Cross-Section Blueprint for the Rafter calculator screen.
 */
@Composable
fun RafterCrossSectionDiagram(
    result: RafterResult,
    unitSystem: UnitSystem,
    precision: FractionPrecision,
    modifier: Modifier = Modifier,
    height: Dp = 216.dp
) {
    val ext = ApexTheme.extended
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = ext.blueprintBg,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
        ) {
            drawBlueprintGrid(ext.blueprintGrid, stepPx = 20.dp.toPx())

            val padX = 28.dp.toPx()
            val padTop = 30.dp.toPx()
            val padBot = 36.dp.toPx()

            val drawW = size.width - padX * 2f
            val drawH = size.height - padTop - padBot

            // Work in half-roof cross-section (ridge on right, wall + overhang on left) for crisp detail
            val totalHoriz = max(1.0, result.netRunInches + result.overhangInches + result.ridgeThicknessInches / 2.0)
            val totalRise = max(12.0, result.riseToPeakInches + result.overhangInches * (result.riseToPeakInches / max(1.0, result.theoreticalRunInches)))
            val scale = min(drawW / totalHoriz.toFloat(), drawH / totalRise.toFloat()) * 0.88f

            val ridgeCenterX = padX + drawW * 0.90f
            val wallX = ridgeCenterX - (result.theoreticalRunInches * scale).toFloat()
            val eaveX = wallX - (result.overhangInches * scale).toFloat()
            val plateY = size.height - padBot - (result.overhangInches * (result.riseToPeakInches / max(1.0, result.theoreticalRunInches)) * scale).toFloat()
            val peakY = plateY - (result.riseToPeakInches * scale).toFloat()
            val eaveY = plateY + (result.overhangInches * (result.riseToPeakInches / max(1.0, result.theoreticalRunInches)) * scale).toFloat()

            val ridgeHalfPx = max(4.dp.toPx(), (result.ridgeThicknessInches / 2.0 * scale).toFloat())
            val rafterThickPx = 11.dp.toPx()

            // Ceiling joist / wall plate reference line
            val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
            drawLine(
                color = ext.blueprintDim.copy(alpha = 0.7f),
                start = Offset(wallX, plateY),
                end = Offset(ridgeCenterX, plateY),
                strokeWidth = 2f,
                pathEffect = dash
            )

            // Wall stud stub under wall plate
            val wallW = max(10.dp.toPx(), 14.dp.toPx())
            val wallH = 26.dp.toPx()
            drawRect(
                color = ext.blueprintLine.copy(alpha = 0.14f),
                topLeft = Offset(wallX, plateY),
                size = Size(wallW, wallH)
            )
            drawRect(
                color = ext.blueprintLine,
                topLeft = Offset(wallX, plateY),
                size = Size(wallW, wallH),
                style = Stroke(width = 2.5f)
            )

            // Ridge board
            val ridgeH = 28.dp.toPx()
            drawRect(
                color = ext.blueprintLine.copy(alpha = 0.22f),
                topLeft = Offset(ridgeCenterX - ridgeHalfPx, peakY - 4.dp.toPx()),
                size = Size(ridgeHalfPx * 2f, ridgeH)
            )
            drawRect(
                color = ext.blueprintLine,
                topLeft = Offset(ridgeCenterX - ridgeHalfPx, peakY - 4.dp.toPx()),
                size = Size(ridgeHalfPx * 2f, ridgeH),
                style = Stroke(width = 2.5f)
            )

            // Rafter body polygon (top edge from eave to ridge face)
            val dx = (ridgeCenterX - ridgeHalfPx) - eaveX
            val dy = peakY - eaveY
            val len = max(1f, kotlin.math.sqrt(dx * dx + dy * dy))
            val nx = -dy / len
            val ny = dx / len
            val rafterPath = Path().apply {
                moveTo(eaveX, eaveY)
                lineTo(ridgeCenterX - ridgeHalfPx, peakY)
                lineTo(ridgeCenterX - ridgeHalfPx, peakY + rafterThickPx)
                lineTo(eaveX, eaveY + rafterThickPx)
                close()
            }
            drawPath(rafterPath, color = ext.blueprintAccent.copy(alpha = 0.22f))
            drawPath(
                rafterPath,
                color = ext.blueprintAccent,
                style = Stroke(width = 3f, join = StrokeJoin.Round)
            )

            // Highlight birdsmouth notch at wall plate
            drawCircle(
                color = ext.slopeSafe,
                radius = 4.5.dp.toPx(),
                center = Offset(wallX + 2.dp.toPx(), plateY)
            )

            // Vertical Rise dimension line on right side of ridge
            val dimColor = ext.blueprintLine
            val riseLineX = ridgeCenterX + ridgeHalfPx + 10.dp.toPx()
            drawLine(dimColor.copy(alpha = 0.6f), Offset(riseLineX, peakY), Offset(riseLineX, plateY), strokeWidth = 2f)
            drawLine(dimColor.copy(alpha = 0.6f), Offset(riseLineX - 4.dp.toPx(), peakY), Offset(riseLineX + 4.dp.toPx(), peakY), strokeWidth = 2f)
            drawLine(dimColor.copy(alpha = 0.6f), Offset(riseLineX - 4.dp.toPx(), plateY), Offset(riseLineX + 4.dp.toPx(), plateY), strokeWidth = 2f)

            // Bottom Run dimension line
            val dimY = size.height - 14.dp.toPx()
            drawLine(dimColor.copy(alpha = 0.65f), Offset(wallX, dimY), Offset(ridgeCenterX - ridgeHalfPx, dimY), strokeWidth = 2f)
            drawLine(dimColor.copy(alpha = 0.65f), Offset(wallX, dimY - 4.dp.toPx()), Offset(wallX, dimY + 4.dp.toPx()), strokeWidth = 2f)
            drawLine(dimColor.copy(alpha = 0.65f), Offset(ridgeCenterX - ridgeHalfPx, dimY - 4.dp.toPx()), Offset(ridgeCenterX - ridgeHalfPx, dimY + 4.dp.toPx()), strokeWidth = 2f)

            // Overhang dim tick
            drawLine(ext.blueprintAccent.copy(alpha = 0.7f), Offset(eaveX, dimY), Offset(wallX, dimY), strokeWidth = 2f)
            drawLine(ext.blueprintAccent.copy(alpha = 0.7f), Offset(eaveX, dimY - 4.dp.toPx()), Offset(eaveX, dimY + 4.dp.toPx()), strokeWidth = 2f)

            // Blueprint Text Labels
            val labelPaint = makeLabelPaint(ext.blueprintLine, 10.5.dp.toPx(), bold = true)
            val accentPaint = makeLabelPaint(ext.blueprintAccent, 11.dp.toPx(), bold = true)
            val subPaint = makeLabelPaint(ext.blueprintDim, 9.5.dp.toPx())

            // Total Rafter Length floating above rafter midpoint
            val midX = (eaveX + ridgeCenterX - ridgeHalfPx) / 2f
            val midY = (eaveY + peakY) / 2f
            val totalLenText = RoofMath.formatLength(result.totalCommonLengthInches, unitSystem, precision)
            drawContext.canvas.nativeCanvas.drawText(
                "RAFTER: $totalLenText",
                midX + nx * 14.dp.toPx() - 12.dp.toPx(),
                midY + ny * 14.dp.toPx() - 10.dp.toPx(),
                accentPaint
            )

            // Run label
            val runText = RoofMath.formatLength(result.netRunInches, unitSystem, precision)
            drawContext.canvas.nativeCanvas.drawText(
                "RUN $runText",
                (wallX + ridgeCenterX) / 2f,
                dimY - 4.dp.toPx(),
                labelPaint
            )

            // Overhang label
            if (result.overhangInches > 0.5) {
                val ohText = RoofMath.formatInchesOnly(result.overhangInches, unitSystem, precision)
                drawContext.canvas.nativeCanvas.drawText(
                    "OH $ohText",
                    (eaveX + wallX) / 2f,
                    dimY + 11.dp.toPx(),
                    subPaint
                )
            }

            // Rise label
            val riseText = RoofMath.formatLength(result.riseToPeakInches, unitSystem, precision)
            drawContext.canvas.nativeCanvas.drawText(
                "RISE",
                riseLineX - 2.dp.toPx(),
                (peakY + plateY) / 2f - 4.dp.toPx(),
                makeLabelPaint(ext.blueprintDim, 8.5.dp.toPx(), align = Paint.Align.RIGHT)
            )
            drawContext.canvas.nativeCanvas.drawText(
                riseText,
                riseLineX - 2.dp.toPx(),
                (peakY + plateY) / 2f + 8.dp.toPx(),
                makeLabelPaint(ext.blueprintLine, 9.5.dp.toPx(), bold = true, align = Paint.Align.RIGHT)
            )

            // Birdsmouth callout
            drawContext.canvas.nativeCanvas.drawText(
                "BIRDSMOUTH",
                wallX + wallW + 4.dp.toPx(),
                plateY + 12.dp.toPx(),
                makeLabelPaint(ext.slopeSafe, 8.5.dp.toPx(), bold = true, align = Paint.Align.LEFT)
            )

            // Plumb cut badge near peak
            drawContext.canvas.nativeCanvas.drawText(
                "PLUMB ${RoofMath.formatDegrees(result.plumbCutDeg)}",
                ridgeCenterX - ridgeHalfPx - 6.dp.toPx(),
                peakY - 12.dp.toPx(),
                makeLabelPaint(ext.blueprintLine, 9.5.dp.toPx(), bold = true, align = Paint.Align.RIGHT)
            )
        }
    }
}

/**
 * Scaled CAD Truss Engineering Elevation Canvas supporting Fink, King Post, Howe, and Scissor trusses.
 */
@Composable
fun TrussElevationDiagram(
    result: TrussResult,
    trussStyle: TrussStyle,
    unitSystem: UnitSystem,
    precision: FractionPrecision,
    modifier: Modifier = Modifier,
    height: Dp = 200.dp
) {
    val ext = ApexTheme.extended
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = ext.blueprintBg,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
        ) {
            drawBlueprintGrid(ext.blueprintGrid, stepPx = 20.dp.toPx())

            val padX = 28.dp.toPx()
            val padTop = 26.dp.toPx()
            val padBot = 34.dp.toPx()

            val drawW = size.width - padX * 2f
            val drawH = size.height - padTop - padBot

            val totalSpanWithOh = max(12.0, result.spanInches + 2.0 * result.overhangInches)
            val rise = max(12.0, result.peakHeightInches)
            val scale = min(drawW / totalSpanWithOh.toFloat(), drawH / rise.toFloat()) * 0.88f

            val cx = size.width * 0.5f
            val halfSpanPx = (result.spanInches / 2.0 * scale).toFloat()
            val ohPx = (result.overhangInches * scale).toFloat()
            val ratio = (result.peakHeightInches / max(1.0, result.spanInches / 2.0)).toFloat()
            val baseY = size.height - padBot
            val peakY = baseY - (result.peakHeightInches * scale).toFloat()

            val leftHeel = Offset(cx - halfSpanPx, baseY)
            val rightHeel = Offset(cx + halfSpanPx, baseY)
            val leftEave = Offset(leftHeel.x - ohPx, baseY + ohPx * ratio)
            val rightEave = Offset(rightHeel.x + ohPx, baseY + ohPx * ratio)
            val peak = Offset(cx, peakY)

            // Interior shaded triangle
            val fillPath = Path().apply {
                moveTo(leftHeel.x, leftHeel.y)
                lineTo(peak.x, peak.y)
                lineTo(rightHeel.x, rightHeel.y)
                if (trussStyle == TrussStyle.SCISSOR) {
                    lineTo(cx, baseY - (baseY - peakY) * 0.42f)
                }
                close()
            }
            drawPath(fillPath, color = ext.blueprintLine.copy(alpha = 0.08f))

            // Wall bearing stubs
            val stubW = 10.dp.toPx()
            val stubH = 12.dp.toPx()
            drawRect(ext.blueprintLine.copy(alpha = 0.25f), Offset(leftHeel.x - stubW / 2f, baseY), Size(stubW, stubH))
            drawRect(ext.blueprintLine.copy(alpha = 0.25f), Offset(rightHeel.x - stubW / 2f, baseY), Size(stubW, stubH))

            // Web members by selected truss engineering style
            val webStroke = 3.dp.toPx()
            val webColor = ext.blueprintLine.copy(alpha = 0.85f)
            when (trussStyle) {
                TrussStyle.KING_POST -> {
                    drawLine(webColor, Offset(cx, baseY), peak, webStroke, StrokeCap.Round)
                }
                TrussStyle.FINK -> {
                    val b1 = Offset(leftHeel.x + (rightHeel.x - leftHeel.x) / 3f, baseY)
                    val b2 = Offset(leftHeel.x + (rightHeel.x - leftHeel.x) * 2f / 3f, baseY)
                    val t1 = Offset((leftHeel.x + peak.x) / 2f, (leftHeel.y + peak.y) / 2f)
                    val t2 = Offset((rightHeel.x + peak.x) / 2f, (rightHeel.y + peak.y) / 2f)
                    drawLine(webColor, b1, t1, webStroke, StrokeCap.Round)
                    drawLine(webColor, b1, peak, webStroke, StrokeCap.Round)
                    drawLine(webColor, b2, peak, webStroke, StrokeCap.Round)
                    drawLine(webColor, b2, t2, webStroke, StrokeCap.Round)
                }
                TrussStyle.HOWE -> {
                    val bMid = Offset(cx, baseY)
                    val b1 = Offset((leftHeel.x + cx) / 2f, baseY)
                    val b2 = Offset((rightHeel.x + cx) / 2f, baseY)
                    val t1 = Offset((leftHeel.x + peak.x) / 2f, (leftHeel.y + peak.y) / 2f)
                    val t2 = Offset((rightHeel.x + peak.x) / 2f, (rightHeel.y + peak.y) / 2f)
                    drawLine(webColor, bMid, peak, webStroke, StrokeCap.Round)
                    drawLine(webColor, b1, t1, webStroke, StrokeCap.Round)
                    drawLine(webColor, b2, t2, webStroke, StrokeCap.Round)
                    drawLine(webColor, bMid, t1, webStroke, StrokeCap.Round)
                    drawLine(webColor, bMid, t2, webStroke, StrokeCap.Round)
                }
                TrussStyle.SCISSOR -> {
                    val vaultPeak = Offset(cx, baseY - (baseY - peakY) * 0.42f)
                    val leftQTop = Offset((leftHeel.x + peak.x) / 2f, (leftHeel.y + peak.y) / 2f)
                    val rightQTop = Offset((rightHeel.x + peak.x) / 2f, (rightHeel.y + peak.y) / 2f)
                    val leftQBot = Offset((leftHeel.x + vaultPeak.x) / 2f, (leftHeel.y + vaultPeak.y) / 2f)
                    val rightQBot = Offset((rightHeel.x + vaultPeak.x) / 2f, (rightHeel.y + vaultPeak.y) / 2f)
                    drawLine(webColor, vaultPeak, peak, webStroke, StrokeCap.Round)
                    drawLine(webColor, leftQBot, leftQTop, webStroke, StrokeCap.Round)
                    drawLine(webColor, rightQBot, rightQTop, webStroke, StrokeCap.Round)
                    drawLine(webColor, leftQBot, peak, webStroke, StrokeCap.Round)
                    drawLine(webColor, rightQBot, peak, webStroke, StrokeCap.Round)
                }
            }

            // Bottom Chord(s)
            val chordStroke = 4.5.dp.toPx()
            if (trussStyle == TrussStyle.SCISSOR) {
                val vaultPeak = Offset(cx, baseY - (baseY - peakY) * 0.42f)
                drawLine(ext.blueprintLine, leftHeel, vaultPeak, chordStroke, StrokeCap.Round)
                drawLine(ext.blueprintLine, rightHeel, vaultPeak, chordStroke, StrokeCap.Round)
            } else {
                drawLine(ext.blueprintLine, leftHeel, rightHeel, chordStroke, StrokeCap.Round)
            }

            // Top Chords (highlighted in safety amber)
            drawLine(ext.blueprintAccent, leftEave, peak, 5.5.dp.toPx(), StrokeCap.Round)
            drawLine(ext.blueprintAccent, rightEave, peak, 5.5.dp.toPx(), StrokeCap.Round)

            // Gusset plate dots at key nodes
            val gussetR = 3.5.dp.toPx()
            drawCircle(ext.blueprintLine, gussetR, peak)
            drawCircle(ext.blueprintLine, gussetR, leftHeel)
            drawCircle(ext.blueprintLine, gussetR, rightHeel)

            // Span dimension line below
            val dimY = size.height - 13.dp.toPx()
            drawLine(ext.blueprintDim, Offset(leftHeel.x, dimY), Offset(rightHeel.x, dimY), 2f)
            drawLine(ext.blueprintDim, Offset(leftHeel.x, dimY - 4.dp.toPx()), Offset(leftHeel.x, dimY + 4.dp.toPx()), 2f)
            drawLine(ext.blueprintDim, Offset(rightHeel.x, dimY - 4.dp.toPx()), Offset(rightHeel.x, dimY + 4.dp.toPx()), 2f)

            val labelPaint = makeLabelPaint(ext.blueprintLine, 10.5.dp.toPx(), bold = true)
            val accentPaint = makeLabelPaint(ext.blueprintAccent, 10.5.dp.toPx(), bold = true)
            val dimPaint = makeLabelPaint(ext.blueprintDim, 9.5.dp.toPx())

            drawContext.canvas.nativeCanvas.drawText(
                "SPAN ${RoofMath.formatLength(result.spanInches, unitSystem, precision)}",
                cx,
                dimY - 4.dp.toPx(),
                labelPaint
            )
            drawContext.canvas.nativeCanvas.drawText(
                "PEAK ${RoofMath.formatLength(result.peakHeightInches, unitSystem, precision)}",
                cx,
                peak.y - 10.dp.toPx(),
                accentPaint
            )
            drawContext.canvas.nativeCanvas.drawText(
                "${result.trussCount} TRUSSES @ ${RoofMath.formatInchesOnly(result.spacingInches, unitSystem, precision)} OC",
                cx,
                size.height - 2.dp.toPx(),
                dimPaint
            )
        }
    }
}
