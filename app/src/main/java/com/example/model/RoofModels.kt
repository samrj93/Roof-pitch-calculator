package com.example.model

enum class UnitSystem(val shortLabel: String, val displayName: String) {
    IMPERIAL("FT/IN", "Imperial (ft / in)"),
    METRIC("M/CM", "Metric (m / cm)")
}

enum class ThemePreference(val label: String) {
    SYSTEM("System"),
    LIGHT("Daylight"),
    DARK("Blueprint")
}

enum class FractionPrecision(val denominator: Int, val label: String) {
    SIXTEENTH(16, "1/16\""),
    EIGHTH(8, "1/8\"")
}

enum class PitchMode(val label: String) {
    SENSOR("Level Sensor"),
    CALCULATE("Calculate")
}

enum class SensorEdge(val label: String, val hint: String) {
    BOTTOM("Bottom Edge", "Rest the bottom edge along the slope"),
    SIDE("Side Edge", "Rest the long side edge along the rafter")
}

enum class SlopeCategory(val label: String, val recommendation: String) {
    FLAT("Low Slope", "Membrane, TPO, or standing seam metal"),
    GENTLE("Shallow Slope", "Ice & water shield + double underlayment"),
    WALKABLE("Standard Walkable", "Asphalt shingles, metal, or architectural tile"),
    MODERATE("Moderate Pitch", "Ideal shedding; shingles, cedar, or standing seam"),
    STEEP("Steep Pitch", "Use roof jacks, toe boards, & safety harness"),
    VERY_STEEP("Very Steep", "Full fall arrest & scaffolding required")
}

enum class RafterType(val label: String) {
    COMMON("Gable / Common"),
    HIP_VALLEY("Hip & Valley")
}

enum class SpanInputMode(val label: String) {
    TOTAL_SPAN("Total Span"),
    HALF_RUN("Half Run")
}

enum class LumberSize(val label: String, val actualDepthInches: Double, val actualDepthMm: Double) {
    L2X4("2×4", 3.5, 89.0),
    L2X6("2×6", 5.5, 140.0),
    L2X8("2×8", 7.25, 184.0),
    L2X10("2×10", 9.25, 235.0),
    L2X12("2×12", 11.25, 286.0)
}

enum class TrussStyle(val label: String, val description: String) {
    FINK("Fink (W)", "Most common residential span"),
    KING_POST("King Post", "Simple short-span sheds & garages"),
    HOWE("Howe", "Heavy load & attic framing"),
    SCISSOR("Scissor", "Vaulted cathedral interior ceiling")
}

enum class RoofGeometry(val label: String, val defaultWastePct: Int) {
    GABLE("Gable", 10),
    HIP("Hip", 15)
}

enum class UnderlaymentType(val label: String, val coverageSqFt: Double) {
    SYNTHETIC("Synthetic (10 sq)", 1000.0),
    FELT_15("#15 Felt (4 sq)", 400.0)
}

enum class AppDestination(val label: String) {
    PITCH("Pitch"),
    RAFTER("Rafter"),
    TRUSS("Truss")
}

data class PitchResult(
    val rise: Double,
    val run: Double,
    val ratio: Double,
    val pitchPer12: Double,
    val pitchPer10: Double,
    val degrees: Double,
    val gradePercent: Double,
    val slopeFactor: Double,
    val plumbCutDeg: Double,
    val seatCutDeg: Double,
    val category: SlopeCategory
)

data class RafterResult(
    val totalSpanInches: Double,
    val theoreticalRunInches: Double,
    val netRunInches: Double,
    val overhangInches: Double,
    val ridgeThicknessInches: Double,
    val ridgeDeductionHorizInches: Double,
    val ridgeDeductionSlopeInches: Double,
    val riseToPeakInches: Double,
    val riseToRidgeFaceInches: Double,
    val lineLengthToWallInches: Double,
    val overhangSlopeInches: Double,
    val totalCommonLengthInches: Double,
    val plumbCutDeg: Double,
    val seatCutDeg: Double,
    val seatWidthInches: Double,
    val heelCutDepthInches: Double,
    val heightAbovePlateInches: Double,
    val notchPerpendicularInches: Double,
    val maxRecommendedNotchInches: Double,
    val birdsmouthSafe: Boolean,
    val recommendedStockFeet: Int,
    // Hip / Valley extras
    val hipRunInches: Double,
    val hipLineLengthToWallInches: Double,
    val hipOverhangSlopeInches: Double,
    val totalHipLengthInches: Double,
    val hipRidgeDeductionInches: Double,
    val hipPlumbCutDeg: Double,
    val hipSeatCutDeg: Double,
    val hipCheekCutDeg: Double,
    val hipDropInches: Double,
    val jackCommonDiff16Inches: Double,
    val jackCommonDiff24Inches: Double,
    val hipRecommendedStockFeet: Int
)

data class TrussResult(
    val spanInches: Double,
    val lengthInches: Double,
    val overhangInches: Double,
    val spacingInches: Double,
    val trussCount: Int,
    val gableEndTrusses: Int,
    val commonTrusses: Int,
    val peakHeightInches: Double,
    val topChordLengthInches: Double,
    val topChordRunInches: Double,
    val webLinearFeetPerTruss: Double,
    val totalLinearFeetPerTruss: Double,
    val totalLumberLinearFeet: Double,
    val totalRoofAreaSqFt: Double,
    val wasteAdjustedAreaSqFt: Double,
    val roofingSquares: Double,
    val roofingSquaresOrder: Int,
    val shingleBundles: Int,
    val sheathingSheets: Int,
    val underlaymentRolls: Int,
    val ridgeLengthFeet: Double,
    val hipLengthFeet: Double,
    val eaveLengthFeet: Double,
    val rakeLengthFeet: Double,
    val ridgeCapBundles: Int,
    val dripEdgePieces: Int,
    val starterStripFeet: Int,
    val estimatedCostTotal: Double?
)

data class MaterialPrices(
    val pricePerTruss: String = "",
    val pricePerSheet: String = "",
    val pricePerBundle: String = "",
    val pricePerRoll: String = "",
    val pricePerRidgeBundle: String = "",
    val pricePerDripEdge: String = ""
) {
    val hasAnyPrice: Boolean
        get() = listOf(
            pricePerTruss, pricePerSheet, pricePerBundle,
            pricePerRoll, pricePerRidgeBundle, pricePerDripEdge
        ).any { (it.toDoubleOrNull() ?: 0.0) > 0.0 }
}
