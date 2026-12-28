package com.example

import com.example.domain.RoofMath
import com.example.model.FractionPrecision
import com.example.model.LumberSize
import com.example.model.MaterialPrices
import com.example.model.RoofGeometry
import com.example.model.SlopeCategory
import com.example.model.TrussStyle
import com.example.model.UnderlaymentType
import com.example.model.UnitSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RoofMathTest {

    @Test
    fun pitch_6_12_computes_exact_angle_grade_and_factor() {
        val result = RoofMath.calculatePitch(rise = 6.0, run = 12.0)
        assertEquals(6.0, result.pitchPer12, 0.001)
        assertEquals(5.0, result.pitchPer10, 0.001)
        assertEquals(26.565, result.degrees, 0.01)
        assertEquals(50.0, result.gradePercent, 0.01)
        assertEquals(1.1180, result.slopeFactor, 0.001)
        assertEquals(26.565, result.plumbCutDeg, 0.01)
        assertEquals(63.435, result.seatCutDeg, 0.01)
        assertEquals(SlopeCategory.WALKABLE, result.category)
    }

    @Test
    fun pitch_12_12_is_45_degrees() {
        val result = RoofMath.pitchFromDegrees(45.0)
        assertEquals(12.0, result.pitchPer12, 0.01)
        assertEquals(100.0, result.gradePercent, 0.1)
        assertEquals(1.4142, result.slopeFactor, 0.001)
    }

    @Test
    fun rafter_common_and_hip_lengths_match_framing_math() {
        // 24 ft span (288 in), 6/12 pitch, 12 in overhang, 1.5 in ridge board, 3.5 in seat
        val res = RoofMath.calculateRafter(
            totalSpanInches = 288.0,
            pitchPer12 = 6.0,
            overhangInches = 12.0,
            ridgeThicknessInches = 1.5,
            seatWidthInches = 3.5,
            lumberSize = LumberSize.L2X8
        )
        // Net run = 144 - 0.75 = 143.25 in
        assertEquals(143.25, res.netRunInches, 0.001)
        // Peak rise = 144 * 0.5 = 72 in (6 ft)
        assertEquals(72.0, res.riseToPeakInches, 0.001)
        // Common line length to wall = 143.25 * sqrt(1.25) = 160.158 in
        assertEquals(160.158, res.lineLengthToWallInches, 0.05)
        // Overhang slope = 12 * sqrt(1.25) = 13.416 in
        assertEquals(13.416, res.overhangSlopeInches, 0.05)
        // Total common = 173.575 in (~14' 5 9/16")
        assertEquals(173.575, res.totalCommonLengthInches, 0.05)
        assertEquals(16, res.recommendedStockFeet)
        assertTrue(res.birdsmouthSafe)

        // Hip line length to wall for 143.25 net run at 6/12 = 143.25 * sqrt(2.25) = 143.25 * 1.5 = 214.875 in
        assertEquals(214.875, res.hipLineLengthToWallInches, 0.01)
        // Hip plumb = 19.47 deg, cheek = 43.31 deg
        assertEquals(19.47, res.hipPlumbCutDeg, 0.05)
        assertEquals(43.31, res.hipCheekCutDeg, 0.05)
    }

    @Test
    fun truss_material_estimation_calculates_count_squares_and_bundles() {
        // 28 ft x 40 ft gable building, 6/12 pitch, 12 in overhang, 24 in OC, 10% waste
        val res = RoofMath.calculateTruss(
            spanInches = 336.0,
            lengthInches = 480.0,
            pitchPer12 = 6.0,
            overhangInches = 12.0,
            spacingInches = 24.0,
            trussStyle = TrussStyle.FINK,
            roofGeometry = RoofGeometry.GABLE,
            wastePct = 10,
            underlaymentType = UnderlaymentType.SYNTHETIC,
            prices = MaterialPrices(pricePerBundle = "35")
        )
        assertEquals(21, res.trussCount)
        assertEquals(2, res.gableEndTrusses)
        assertEquals(19, res.commonTrusses)
        // Peak height = 14 ft = 168 * 0.5 = 84 in (7 ft)
        assertEquals(84.0, res.peakHeightInches, 0.01)
        // Footprint with 1 ft overhang each side = 30 ft x 42 ft = 1260 sq ft
        // Slope area = 1260 * 1.11803 = 1408.7 sq ft
        assertEquals(1408.7, res.totalRoofAreaSqFt, 1.0)
        // With 10% waste = 1549.6 sq ft -> 15.5 squares -> 47 shingle bundles
        assertEquals(15.5, res.roofingSquares, 0.1)
        assertEquals(47, res.shingleBundles)
        assertEquals(49, res.sheathingSheets)
        assertEquals(2, res.underlaymentRolls)
        assertEquals(47 * 35.0, res.estimatedCostTotal ?: 0.0, 0.01)
    }

    @Test
    fun length_formatting_reduces_imperial_fractions() {
        assertEquals("14' 5 1/2\"", RoofMath.formatLength(173.5, UnitSystem.IMPERIAL, FractionPrecision.SIXTEENTH))
        assertEquals("6' 0\"", RoofMath.formatLength(72.0, UnitSystem.IMPERIAL, FractionPrecision.SIXTEENTH))
        assertEquals("1.000 m", RoofMath.formatLength(39.37007874, UnitSystem.METRIC, FractionPrecision.SIXTEENTH))
    }
}
