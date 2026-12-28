package com.example.domain

import com.example.model.FractionPrecision
import com.example.model.LumberSize
import com.example.model.MaterialPrices
import com.example.model.PitchResult
import com.example.model.RafterResult
import com.example.model.RoofGeometry
import com.example.model.SlopeCategory
import com.example.model.TrussResult
import com.example.model.TrussStyle
import com.example.model.UnderlaymentType
import com.example.model.UnitSystem
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt

object RoofMath {

    private const val SQRT_2 = 1.4142135623730951
    private const val INCHES_PER_FOOT = 12.0
    private const val INCHES_PER_METER = 39.37007874015748
    private const val CM_PER_INCH = 2.54
    private const val SQFT_PER_SQM = 10.763910416709722

    fun calculatePitch(rise: Double, run: Double): PitchResult {
        val safeRun = if (run > 0.0001) run else 12.0
        val safeRise = rise.coerceAtLeast(0.0)
        val ratio = safeRise / safeRun
        val pitchPer12 = ratio * 12.0
        val pitchPer10 = ratio * 10.0
        val radians = atan(ratio)
        val degrees = Math.toDegrees(radians)
        val gradePercent = ratio * 100.0
        val slopeFactor = sqrt(1.0 + ratio * ratio)
        val plumbCutDeg = degrees
        val seatCutDeg = (90.0 - degrees).coerceAtLeast(0.0)

        return PitchResult(
            rise = safeRise,
            run = safeRun,
            ratio = ratio,
            pitchPer12 = pitchPer12,
            pitchPer10 = pitchPer10,
            degrees = degrees,
            gradePercent = gradePercent,
            slopeFactor = slopeFactor,
            plumbCutDeg = plumbCutDeg,
            seatCutDeg = seatCutDeg,
            category = classifySlope(pitchPer12)
        )
    }

    fun pitchFromDegrees(degrees: Double): PitchResult {
        val clamped = degrees.coerceIn(0.0, 80.0)
        val ratio = kotlin.math.tan(Math.toRadians(clamped))
        return calculatePitch(rise = ratio * 12.0, run = 12.0)
    }

    fun pitchFromGrade(gradePercent: Double): PitchResult {
        val clamped = gradePercent.coerceIn(0.0, 400.0)
        val ratio = clamped / 100.0
        return calculatePitch(rise = ratio * 12.0, run = 12.0)
    }

    fun classifySlope(pitchPer12: Double): SlopeCategory = when {
        pitchPer12 < 2.0 -> SlopeCategory.FLAT
        pitchPer12 < 4.0 -> SlopeCategory.GENTLE
        pitchPer12 <= 6.5 -> SlopeCategory.WALKABLE
        pitchPer12 <= 9.0 -> SlopeCategory.MODERATE
        pitchPer12 <= 12.0 -> SlopeCategory.STEEP
        else -> SlopeCategory.VERY_STEEP
    }

    fun calculateRafter(
        totalSpanInches: Double,
        pitchPer12: Double,
        overhangInches: Double,
        ridgeThicknessInches: Double,
        seatWidthInches: Double,
        lumberSize: LumberSize
    ): RafterResult {
        val safeSpan = totalSpanInches.coerceAtLeast(12.0)
        val safePitch = pitchPer12.coerceIn(0.0, 36.0)
        val safeOverhang = overhangInches.coerceAtLeast(0.0)
        val safeRidge = ridgeThicknessInches.coerceIn(0.0, 6.0)
        val safeSeat = seatWidthInches.coerceIn(0.0, 12.0)

        val ratio = safePitch / 12.0
        val pitchRad = atan(ratio)
        val pitchDeg = Math.toDegrees(pitchRad)
        val slopeFactor = sqrt(1.0 + ratio * ratio)

        val theoreticalRun = safeSpan / 2.0
        val ridgeDedHoriz = safeRidge / 2.0
        val netRun = max(0.0, theoreticalRun - ridgeDedHoriz)
        val ridgeDedSlope = ridgeDedHoriz * slopeFactor

        val riseToPeak = theoreticalRun * ratio
        val riseToRidgeFace = netRun * ratio
        val lineLengthToWall = netRun * slopeFactor
        val overhangSlope = safeOverhang * slopeFactor
        val totalCommonLength = lineLengthToWall + overhangSlope

        val plumbCutDeg = pitchDeg
        val seatCutDeg = 90.0 - pitchDeg

        // Birdsmouth geometry
        val heelCutDepth = safeSeat * ratio
        val plumbDepth = lumberSize.actualDepthInches * slopeFactor
        val heightAbovePlate = max(0.0, plumbDepth - heelCutDepth)
        val notchPerpendicular = heelCutDepth * cos(pitchRad)
        val maxRecommendedNotch = lumberSize.actualDepthInches / 3.0
        val birdsmouthSafe = notchPerpendicular <= maxRecommendedNotch + 0.01

        // Standard lumber lengths in feet (even lengths 8..24)
        val commonStockFt = pickStockLengthFeet(totalCommonLength)

        // Hip / Valley math (standard 90° corner => 45° plan run)
        val hipSlopeFactorRatio = sqrt(2.0 + ratio * ratio) // multiplied by common run
        val hipRun = netRun * SQRT_2
        val hipRidgeDed = ridgeDedHoriz * hipSlopeFactorRatio
        val hipLineToWall = netRun * hipSlopeFactorRatio
        val hipOverhangSlope = safeOverhang * hipSlopeFactorRatio
        val totalHipLength = hipLineToWall + hipOverhangSlope

        val hipPitchRad = atan(ratio / SQRT_2)
        val hipPitchDeg = Math.toDegrees(hipPitchRad)
        val hipSeatDeg = 90.0 - hipPitchDeg
        // Cheek cut bevel angle measured against rafter edge (Construction Master Pro standard)
        val hipCheekDeg = Math.toDegrees(atan(cos(hipPitchRad)))
        // Hip drop along top outer edges to align with common roof plane
        val hipDrop = (lumberSize.actualDepthInches.coerceAtLeast(1.5) * 0.0) + (0.75 * (ratio / SQRT_2))

        val jackDiff16 = 16.0 * slopeFactor
        val jackDiff24 = 24.0 * slopeFactor
        val hipStockFt = pickStockLengthFeet(totalHipLength)

        return RafterResult(
            totalSpanInches = safeSpan,
            theoreticalRunInches = theoreticalRun,
            netRunInches = netRun,
            overhangInches = safeOverhang,
            ridgeThicknessInches = safeRidge,
            ridgeDeductionHorizInches = ridgeDedHoriz,
            ridgeDeductionSlopeInches = ridgeDedSlope,
            riseToPeakInches = riseToPeak,
            riseToRidgeFaceInches = riseToRidgeFace,
            lineLengthToWallInches = lineLengthToWall,
            overhangSlopeInches = overhangSlope,
            totalCommonLengthInches = totalCommonLength,
            plumbCutDeg = plumbCutDeg,
            seatCutDeg = seatCutDeg,
            seatWidthInches = safeSeat,
            heelCutDepthInches = heelCutDepth,
            heightAbovePlateInches = heightAbovePlate,
            notchPerpendicularInches = notchPerpendicular,
            maxRecommendedNotchInches = maxRecommendedNotch,
            birdsmouthSafe = birdsmouthSafe,
            recommendedStockFeet = commonStockFt,
            hipRunInches = hipRun,
            hipLineLengthToWallInches = hipLineToWall,
            hipOverhangSlopeInches = hipOverhangSlope,
            totalHipLengthInches = totalHipLength,
            hipRidgeDeductionInches = hipRidgeDed,
            hipPlumbCutDeg = hipPitchDeg,
            hipSeatCutDeg = hipSeatDeg,
            hipCheekCutDeg = hipCheekDeg,
            hipDropInches = hipDrop,
            jackCommonDiff16Inches = jackDiff16,
            jackCommonDiff24Inches = jackDiff24,
            hipRecommendedStockFeet = hipStockFt
        )
    }

    fun calculateTruss(
        spanInches: Double,
        lengthInches: Double,
        pitchPer12: Double,
        overhangInches: Double,
        spacingInches: Double,
        trussStyle: TrussStyle,
        roofGeometry: RoofGeometry,
        wastePct: Int,
        underlaymentType: UnderlaymentType,
        prices: MaterialPrices
    ): TrussResult {
        val safeSpan = spanInches.coerceAtLeast(24.0)
        val safeLength = lengthInches.coerceAtLeast(24.0)
        val safePitch = pitchPer12.coerceIn(0.0, 36.0)
        val safeOverhang = overhangInches.coerceAtLeast(0.0)
        val safeSpacing = spacingInches.coerceAtLeast(8.0)
        val safeWaste = wastePct.coerceIn(0, 40)

        val ratio = safePitch / 12.0
        val slopeFactor = sqrt(1.0 + ratio * ratio)

        val halfSpan = safeSpan / 2.0
        val peakHeight = halfSpan * ratio
        val topChordRun = halfSpan + safeOverhang
        val topChordLength = topChordRun * slopeFactor

        val trussCount = (floor(safeLength / safeSpacing).toInt() + 1).coerceAtLeast(2)
        val gableEndTrusses = if (roofGeometry == RoofGeometry.GABLE) 2 else 0
        val commonTrusses = (trussCount - gableEndTrusses).coerceAtLeast(0)

        // Exact chord + web lengths in inches for lumber estimate
        val webInches = when (trussStyle) {
            TrussStyle.KING_POST -> {
                peakHeight
            }
            TrussStyle.FINK -> {
                // Bottom chord panel nodes at 1/3 and 2/3 of span
                // Top chord panel nodes at 1/4 and 3/4 of span
                val hHalf = peakHeight * 0.5
                val dxOuter = halfSpan / 3.0 - halfSpan / 2.0 // -halfSpan/6
                val dyOuter = hHalf
                val outerStrut = sqrt(dxOuter * dxOuter + dyOuter * dyOuter)

                val dxInner = halfSpan - halfSpan / 3.0 // 2/3? No: center peak to 1/3 bottom node
                val innerTieX = halfSpan / 3.0 // distance from center to 1/3 node
                val innerDiag = sqrt(innerTieX * innerTieX + peakHeight * peakHeight)
                2.0 * (outerStrut + innerDiag)
            }
            TrussStyle.HOWE -> {
                val hHalf = peakHeight * 0.5
                val quarterRun = halfSpan / 2.0
                val diag = sqrt(quarterRun * quarterRun + hHalf * hHalf)
                peakHeight + 2.0 * hHalf + 2.0 * diag
            }
            TrussStyle.SCISSOR -> {
                // Vaulted bottom chords slope at half the top pitch
                val vaultPeak = peakHeight * 0.5
                val vaultChord = sqrt(halfSpan * halfSpan + vaultPeak * vaultPeak)
                val centerKing = peakHeight - vaultPeak
                val quarterX = halfSpan * 0.5
                val quarterTopY = peakHeight * 0.5
                val quarterBotY = vaultPeak * 0.5
                val diagMid = sqrt(quarterX * quarterX + (peakHeight - quarterBotY) * (peakHeight - quarterBotY))
                // Replace flat bottom chord delta by adding extra length from vault chords
                val extraBottomChord = (2.0 * vaultChord) - safeSpan
                extraBottomChord + centerKing + 2.0 * (quarterTopY - quarterBotY) + 2.0 * diagMid
            }
        }

        val perTrussInches = (2.0 * topChordLength) + safeSpan + webInches
        val totalFeetPerTruss = perTrussInches / INCHES_PER_FOOT
        val webFeetPerTruss = webInches / INCHES_PER_FOOT
        val totalLumberLinearFeet = totalFeetPerTruss * trussCount

        // Roof surface area (exact slope-adjusted footprint including eaves & gable rake overhangs)
        val totalFootprintWidthFt = (safeSpan + 2.0 * safeOverhang) / INCHES_PER_FOOT
        val totalFootprintLengthFt = (safeLength + 2.0 * safeOverhang) / INCHES_PER_FOOT
        val totalRoofAreaSqFt = totalFootprintWidthFt * totalFootprintLengthFt * slopeFactor
        val wasteAdjustedAreaSqFt = totalRoofAreaSqFt * (1.0 + safeWaste / 100.0)

        val roofingSquares = wasteAdjustedAreaSqFt / 100.0
        val roofingSquaresOrder = ceil(roofingSquares).toInt()
        val shingleBundles = ceil(roofingSquares * 3.0).toInt()
        val sheathingSheets = ceil(wasteAdjustedAreaSqFt / 32.0).toInt()
        val underlaymentRolls = ceil(wasteAdjustedAreaSqFt / underlaymentType.coverageSqFt).toInt()

        val ridgeLengthFt: Double
        val hipLengthFt: Double
        val eaveLengthFt: Double
        val rakeLengthFt: Double
        if (roofGeometry == RoofGeometry.GABLE) {
            ridgeLengthFt = totalFootprintLengthFt
            hipLengthFt = 0.0
            eaveLengthFt = 2.0 * totalFootprintLengthFt
            rakeLengthFt = 4.0 * (topChordLength / INCHES_PER_FOOT)
        } else {
            val lFt = totalFootprintLengthFt
            val wFt = totalFootprintWidthFt
            ridgeLengthFt = max(0.0, lFt - wFt)
            val hipFactor = sqrt(2.0 + ratio * ratio)
            hipLengthFt = 4.0 * (wFt / 2.0) * hipFactor
            eaveLengthFt = 2.0 * (lFt + wFt)
            rakeLengthFt = 0.0
        }

        val ridgeCapBundles = ceil((ridgeLengthFt + hipLengthFt) / 35.0).toInt().coerceAtLeast(1)
        val dripEdgePieces = ceil((eaveLengthFt + rakeLengthFt) / 10.0).toInt()
        val starterStripFeet = ceil(eaveLengthFt).toInt()

        val estimatedCost = if (prices.hasAnyPrice) {
            val cTruss = (prices.pricePerTruss.toDoubleOrNull() ?: 0.0) * trussCount
            val cSheet = (prices.pricePerSheet.toDoubleOrNull() ?: 0.0) * sheathingSheets
            val cBundle = (prices.pricePerBundle.toDoubleOrNull() ?: 0.0) * shingleBundles
            val cRoll = (prices.pricePerRoll.toDoubleOrNull() ?: 0.0) * underlaymentRolls
            val cRidge = (prices.pricePerRidgeBundle.toDoubleOrNull() ?: 0.0) * ridgeCapBundles
            val cDrip = (prices.pricePerDripEdge.toDoubleOrNull() ?: 0.0) * dripEdgePieces
            cTruss + cSheet + cBundle + cRoll + cRidge + cDrip
        } else {
            null
        }

        return TrussResult(
            spanInches = safeSpan,
            lengthInches = safeLength,
            overhangInches = safeOverhang,
            spacingInches = safeSpacing,
            trussCount = trussCount,
            gableEndTrusses = gableEndTrusses,
            commonTrusses = commonTrusses,
            peakHeightInches = peakHeight,
            topChordLengthInches = topChordLength,
            topChordRunInches = topChordRun,
            webLinearFeetPerTruss = webFeetPerTruss,
            totalLinearFeetPerTruss = totalFeetPerTruss,
            totalLumberLinearFeet = totalLumberLinearFeet,
            totalRoofAreaSqFt = totalRoofAreaSqFt,
            wasteAdjustedAreaSqFt = wasteAdjustedAreaSqFt,
            roofingSquares = roofingSquares,
            roofingSquaresOrder = roofingSquaresOrder,
            shingleBundles = shingleBundles,
            sheathingSheets = sheathingSheets,
            underlaymentRolls = underlaymentRolls,
            ridgeLengthFeet = ridgeLengthFt,
            hipLengthFeet = hipLengthFt,
            eaveLengthFeet = eaveLengthFt,
            rakeLengthFeet = rakeLengthFt,
            ridgeCapBundles = ridgeCapBundles,
            dripEdgePieces = dripEdgePieces,
            starterStripFeet = starterStripFeet,
            estimatedCostTotal = estimatedCost
        )
    }

    private fun pickStockLengthFeet(lengthInches: Double): Int {
        val neededFeet = lengthInches / INCHES_PER_FOOT
        val stockSizes = listOf(8, 10, 12, 14, 16, 18, 20, 22, 24)
        return stockSizes.firstOrNull { it >= neededFeet } ?: (ceil(neededFeet / 2.0).toInt() * 2)
    }

    // Conversion helpers between display units and canonical inches
    fun feetToInches(feet: Double): Double = feet * INCHES_PER_FOOT
    fun metersToInches(meters: Double): Double = meters * INCHES_PER_METER
    fun cmToInches(cm: Double): Double = cm / CM_PER_INCH
    fun inchesToMeters(inches: Double): Double = inches / INCHES_PER_METER
    fun inchesToCm(inches: Double): Double = inches * CM_PER_INCH
    fun sqFtToSqM(sqFt: Double): Double = sqFt / SQFT_PER_SQM

    fun formatLength(
        inches: Double,
        unitSystem: UnitSystem,
        precision: FractionPrecision = FractionPrecision.SIXTEENTH,
        preferShortUnit: Boolean = false
    ): String {
        val absIn = abs(inches)
        val sign = if (inches < -0.001) "-" else ""
        return if (unitSystem == UnitSystem.IMPERIAL) {
            if (preferShortUnit && absIn < 18.0) {
                sign + formatInchesFraction(absIn, precision) + "\""
            } else {
                val denom = precision.denominator
                val totalUnits = (absIn * denom).roundToInt()
                val wholeFeet = totalUnits / (12 * denom)
                val remUnits = totalUnits % (12 * denom)
                val wholeInches = remUnits / denom
                val fracNum = remUnits % denom
                val fracStr = formatReducedFraction(fracNum, denom)
                when {
                    wholeFeet == 0 && fracStr.isEmpty() -> "$sign$wholeInches\""
                    wholeFeet == 0 -> "$sign$wholeInches $fracStr\""
                    wholeInches == 0 && fracStr.isEmpty() -> "$sign$wholeFeet' 0\""
                    fracStr.isEmpty() -> "$sign$wholeFeet' $wholeInches\""
                    else -> "$sign$wholeFeet' $wholeInches $fracStr\""
                }
            }
        } else {
            val meters = absIn / INCHES_PER_METER
            if (preferShortUnit || meters < 0.9995) {
                val cm = absIn * CM_PER_INCH
                String.format(Locale.US, "%s%.1f cm", sign, cm)
            } else {
                String.format(Locale.US, "%s%.3f m", sign, meters)
            }
        }
    }

    fun formatInchesOnly(inches: Double, unitSystem: UnitSystem, precision: FractionPrecision): String {
        return if (unitSystem == UnitSystem.IMPERIAL) {
            formatInchesFraction(inches, precision) + "\""
        } else {
            String.format(Locale.US, "%.1f cm", inches * CM_PER_INCH)
        }
    }

    private fun formatInchesFraction(inches: Double, precision: FractionPrecision): String {
        val denom = precision.denominator
        val totalUnits = (abs(inches) * denom).roundToInt()
        val whole = totalUnits / denom
        val fracNum = totalUnits % denom
        val fracStr = formatReducedFraction(fracNum, denom)
        return when {
            fracStr.isEmpty() -> "$whole"
            whole == 0 -> fracStr
            else -> "$whole $fracStr"
        }
    }

    private fun formatReducedFraction(num: Int, denom: Int): String {
        if (num == 0) return ""
        val g = gcd(num, denom)
        return "${num / g}/${denom / g}"
    }

    private fun gcd(a: Int, b: Int): Int = if (b == 0) a else gcd(b, a % b)

    fun formatPitchRatio(pitchPer12: Double, unitSystem: UnitSystem): String {
        return if (unitSystem == UnitSystem.IMPERIAL) {
            String.format(Locale.US, "%.1f : 12", pitchPer12).replace(".0 :", " :")
        } else {
            val per10 = pitchPer12 * (10.0 / 12.0)
            String.format(Locale.US, "%.1f : 10", per10).replace(".0 :", " :")
        }
    }

    fun formatDegrees(deg: Double): String = String.format(Locale.US, "%.1f°", deg)

    fun formatArea(sqFt: Double, unitSystem: UnitSystem): String = if (unitSystem == UnitSystem.IMPERIAL) {
        String.format(Locale.US, "%,.0f sq ft", sqFt)
    } else {
        String.format(Locale.US, "%,.1f m²", sqFt / SQFT_PER_SQM)
    }

    fun formatLinearRun(feet: Double, unitSystem: UnitSystem): String = if (unitSystem == UnitSystem.IMPERIAL) {
        String.format(Locale.US, "%,.1f ft", feet)
    } else {
        String.format(Locale.US, "%,.1f m", feet * 0.3048)
    }

    fun buildRafterShareText(
        result: RafterResult,
        pitchPer12: Double,
        lumberSize: LumberSize,
        includeHip: Boolean,
        unitSystem: UnitSystem,
        precision: FractionPrecision
    ): String = buildString {
        appendLine("APEX ROOF — RAFTER CUT SHEET")
        appendLine("============================")
        appendLine("Pitch: ${formatPitchRatio(pitchPer12, unitSystem)} (${formatDegrees(result.plumbCutDeg)})")
        appendLine("Total Span: ${formatLength(result.totalSpanInches, unitSystem, precision)}")
        appendLine("Lumber Size: ${lumberSize.label}")
        appendLine("Ridge Thickness: ${formatInchesOnly(result.ridgeThicknessInches, unitSystem, precision)}")
        appendLine("Overhang: ${formatInchesOnly(result.overhangInches, unitSystem, precision)}")
        appendLine()
        appendLine("COMMON RAFTER")
        appendLine("• Total Length: ${formatLength(result.totalCommonLengthInches, unitSystem, precision)}")
        appendLine("• Ridge to Wall: ${formatLength(result.lineLengthToWallInches, unitSystem, precision)}")
        appendLine("• Tail Overhang: ${formatLength(result.overhangSlopeInches, unitSystem, precision)}")
        appendLine("• Peak Rise: ${formatLength(result.riseToPeakInches, unitSystem, precision)}")
        appendLine("• Plumb Cut (Miter): ${formatDegrees(result.plumbCutDeg)}")
        appendLine("• Seat / Level Cut: ${formatDegrees(result.seatCutDeg)}")
        appendLine("• Birdsmouth Heel: ${formatInchesOnly(result.heelCutDepthInches, unitSystem, precision)}")
        appendLine("• Height Above Plate: ${formatInchesOnly(result.heightAbovePlateInches, unitSystem, precision)}")
        appendLine("• Suggested Stock: ${result.recommendedStockFeet}' ${lumberSize.label}")
        if (includeHip) {
            appendLine()
            appendLine("HIP / VALLEY RAFTER")
            appendLine("• Total Length: ${formatLength(result.totalHipLengthInches, unitSystem, precision)}")
            appendLine("• Ridge to Wall: ${formatLength(result.hipLineLengthToWallInches, unitSystem, precision)}")
            appendLine("• Plumb Cut: ${formatDegrees(result.hipPlumbCutDeg)}")
            appendLine("• Cheek Bevel: ${formatDegrees(result.hipCheekCutDeg)}")
            appendLine("• Jack Diff (16\" OC): ${formatInchesOnly(result.jackCommonDiff16Inches, unitSystem, precision)}")
            appendLine("• Jack Diff (24\" OC): ${formatInchesOnly(result.jackCommonDiff24Inches, unitSystem, precision)}")
            appendLine("• Suggested Stock: ${result.hipRecommendedStockFeet}' ${lumberSize.label}")
        }
    }

    fun buildTrussShareText(
        result: TrussResult,
        pitchPer12: Double,
        trussStyle: TrussStyle,
        roofGeometry: RoofGeometry,
        wastePct: Int,
        unitSystem: UnitSystem,
        precision: FractionPrecision
    ): String = buildString {
        appendLine("APEX ROOF — TRUSS & MATERIAL ESTIMATE")
        appendLine("=====================================")
        appendLine("Style: ${trussStyle.label} (${roofGeometry.label} Roof)")
        appendLine("Dimensions: ${formatLength(result.spanInches, unitSystem, precision)} × ${formatLength(result.lengthInches, unitSystem, precision)}")
        appendLine("Pitch: ${formatPitchRatio(pitchPer12, unitSystem)} | Waste: $wastePct%")
        appendLine()
        appendLine("TRUSS SPECS")
        appendLine("• Total Trusses: ${result.trussCount} (${formatInchesOnly(result.spacingInches, unitSystem, precision)} OC)")
        appendLine("• Peak Height: ${formatLength(result.peakHeightInches, unitSystem, precision)}")
        appendLine("• Top Chord Length: ${formatLength(result.topChordLengthInches, unitSystem, precision)}")
        appendLine("• Est. Total Truss Lumber: ${formatLinearRun(result.totalLumberLinearFeet, unitSystem)}")
        appendLine()
        appendLine("MATERIAL TAKE-OFF")
        appendLine("• Roof Area (slope-adj): ${formatArea(result.totalRoofAreaSqFt, unitSystem)}")
        appendLine("• Area w/ $wastePct% Waste: ${formatArea(result.wasteAdjustedAreaSqFt, unitSystem)}")
        appendLine("• Roofing Squares: ${String.format(Locale.US, "%.1f", result.roofingSquares)} (${result.roofingSquaresOrder} order)")
        appendLine("• Shingle Bundles: ${result.shingleBundles}")
        appendLine("• Sheathing (4'×8'): ${result.sheathingSheets} sheets")
        appendLine("• Underlayment: ${result.underlaymentRolls} rolls")
        appendLine("• Ridge Cap: ${result.ridgeCapBundles} bundles")
        appendLine("• Drip Edge (10'): ${result.dripEdgePieces} pieces")
        appendLine("• Starter Strip: ${formatLinearRun(result.starterStripFeet.toDouble(), unitSystem)}")
        result.estimatedCostTotal?.let {
            appendLine()
            appendLine("Estimated Material Cost: $${String.format(Locale.US, "%,.2f", it)}")
        }
    }
}
