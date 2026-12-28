package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.RoofPreferencesRepository
import com.example.domain.RoofMath
import com.example.model.AppDestination
import com.example.model.FractionPrecision
import com.example.model.LumberSize
import com.example.model.MaterialPrices
import com.example.model.PitchMode
import com.example.model.PitchResult
import com.example.model.RafterResult
import com.example.model.RafterType
import com.example.model.RoofGeometry
import com.example.model.SensorEdge
import com.example.model.SpanInputMode
import com.example.model.ThemePreference
import com.example.model.TrussResult
import com.example.model.TrussStyle
import com.example.model.UnderlaymentType
import com.example.model.UnitSystem
import com.example.sensor.InclinometerReading
import com.example.sensor.InclinometerSensor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs

data class ApexRoofUiState(
    val currentDestination: AppDestination = AppDestination.PITCH,
    val unitSystem: UnitSystem = UnitSystem.IMPERIAL,
    val themePreference: ThemePreference = ThemePreference.LIGHT,
    val fractionPrecision: FractionPrecision = FractionPrecision.SIXTEENTH,
    val showSettingsSheet: Boolean = false,

    // Pitch tab
    val pitchMode: PitchMode = PitchMode.SENSOR,
    val sensorEdge: SensorEdge = SensorEdge.BOTTOM,
    val sensorReading: InclinometerReading = InclinometerReading(),
    val isSensorHeld: Boolean = false,
    val heldSignedAngleDeg: Double = 0.0,
    val zeroOffsetDeg: Double = 0.0,
    val pitchRiseInput: String = "6",
    val pitchRunInput: String = "12",
    val pitchDegreesInput: String = "26.6",
    val pitchGradeInput: String = "50.0",
    val manualPitch: PitchResult = RoofMath.calculatePitch(6.0, 12.0),

    // Rafter tab
    val rafterType: RafterType = RafterType.COMMON,
    val spanInputMode: SpanInputMode = SpanInputMode.TOTAL_SPAN,
    val rafterSpanPrimaryInput: String = "24", // ft in imperial, m in metric
    val rafterPitchInput: String = "6",       // rise per 12 (or per 10 in metric)
    val rafterOverhangInput: String = "12",   // in in imperial, cm in metric
    val rafterRidgeThicknessInput: String = "1.5", // in or cm
    val rafterSeatWidthInput: String = "3.5",      // in or cm (wall plate width)
    val rafterLumberSize: LumberSize = LumberSize.L2X8,
    val rafterResult: RafterResult = RoofMath.calculateRafter(
        totalSpanInches = 288.0,
        pitchPer12 = 6.0,
        overhangInches = 12.0,
        ridgeThicknessInches = 1.5,
        seatWidthInches = 3.5,
        lumberSize = LumberSize.L2X8
    ),

    // Truss tab
    val trussStyle: TrussStyle = TrussStyle.FINK,
    val roofGeometry: RoofGeometry = RoofGeometry.GABLE,
    val trussSpanInput: String = "28",        // ft or m
    val trussLengthInput: String = "40",      // ft or m
    val trussPitchInput: String = "6",        // rise per 12 (or per 10)
    val trussOverhangInput: String = "12",    // in or cm
    val trussSpacingInches: Double = 24.0,    // 16 or 24 in (or ~40 / 60 cm)
    val trussWastePct: Int = 10,
    val underlaymentType: UnderlaymentType = UnderlaymentType.SYNTHETIC,
    val prices: MaterialPrices = MaterialPrices(),
    val showPricingInputs: Boolean = false,
    val trussResult: TrussResult = RoofMath.calculateTruss(
        spanInches = 336.0,
        lengthInches = 480.0,
        pitchPer12 = 6.0,
        overhangInches = 12.0,
        spacingInches = 24.0,
        trussStyle = TrussStyle.FINK,
        roofGeometry = RoofGeometry.GABLE,
        wastePct = 10,
        underlaymentType = UnderlaymentType.SYNTHETIC,
        prices = MaterialPrices()
    ),

    val statusMessage: String? = null
) {
    val activeSensorSignedAngleDeg: Double
        get() {
            val base = if (isSensorHeld) heldSignedAngleDeg else sensorReading.signedAngleDegrees
            return (base - zeroOffsetDeg).coerceIn(-89.9, 89.9)
        }

    val activeSensorPitch: PitchResult
        get() = RoofMath.pitchFromDegrees(abs(activeSensorSignedAngleDeg))

    val rafterPitchPer12: Double
        get() {
            val raw = rafterPitchInput.toDoubleOrNull()?.coerceIn(0.0, 36.0) ?: 6.0
            return if (unitSystem == UnitSystem.IMPERIAL) raw else raw * (12.0 / 10.0)
        }

    val trussPitchPer12: Double
        get() {
            val raw = trussPitchInput.toDoubleOrNull()?.coerceIn(0.0, 36.0) ?: 6.0
            return if (unitSystem == UnitSystem.IMPERIAL) raw else raw * (12.0 / 10.0)
        }
}

class ApexRoofViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepository = RoofPreferencesRepository(application)
    private val sensor = InclinometerSensor(application)

    private val _uiState = MutableStateFlow(ApexRoofUiState())
    val uiState: StateFlow<ApexRoofUiState> = _uiState.asStateFlow()

    private var hasAppliedInitialPrefs = false

    init {
        viewModelScope.launch {
            prefsRepository.preferencesFlow.collect { prefs ->
                _uiState.update { state ->
                    val shouldApplyPitch = !hasAppliedInitialPrefs
                    hasAppliedInitialPrefs = true
                    val pitchStr = if (prefs.unitSystem == UnitSystem.IMPERIAL) {
                        trimNum(prefs.lastPitchPer12)
                    } else {
                        trimNum(prefs.lastPitchPer12 * (10.0 / 12.0))
                    }
                    val updated = state.copy(
                        unitSystem = prefs.unitSystem,
                        themePreference = prefs.themePreference,
                        fractionPrecision = prefs.fractionPrecision,
                        pitchRiseInput = if (shouldApplyPitch) pitchStr else state.pitchRiseInput,
                        pitchRunInput = if (shouldApplyPitch) {
                            if (prefs.unitSystem == UnitSystem.IMPERIAL) "12" else "10"
                        } else state.pitchRunInput,
                        rafterPitchInput = if (shouldApplyPitch) pitchStr else state.rafterPitchInput,
                        trussPitchInput = if (shouldApplyPitch) pitchStr else state.trussPitchInput
                    )
                    recomputeAll(updated)
                }
            }
        }

        viewModelScope.launch {
            sensor.reading.collect { reading ->
                _uiState.update { it.copy(sensorReading = reading) }
            }
        }
    }

    fun startSensor() {
        sensor.setEdge(_uiState.value.sensorEdge)
        sensor.start()
    }

    fun stopSensor() {
        sensor.stop()
    }

    override fun onCleared() {
        sensor.stop()
        super.onCleared()
    }

    fun navigateTo(destination: AppDestination) {
        _uiState.update { it.copy(currentDestination = destination) }
    }

    fun setSettingsSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showSettingsSheet = visible) }
    }

    fun toggleUnitSystem() {
        val next = if (_uiState.value.unitSystem == UnitSystem.IMPERIAL) UnitSystem.METRIC else UnitSystem.IMPERIAL
        setUnitSystem(next)
    }

    fun setUnitSystem(newUnit: UnitSystem) {
        val current = _uiState.value
        if (current.unitSystem == newUnit) return

        // Convert current numeric inputs seamlessly so measurements stay physically identical
        val pitchPer12 = current.manualPitch.pitchPer12
        val rafterSpanIn = parseMajorToInches(current.rafterSpanPrimaryInput, current.unitSystem) *
            (if (current.spanInputMode == SpanInputMode.HALF_RUN) 2.0 else 1.0)
        val rafterPitch12 = current.rafterPitchPer12
        val rafterOverhangIn = parseMinorToInches(current.rafterOverhangInput, current.unitSystem)
        val rafterRidgeIn = parseMinorToInches(current.rafterRidgeThicknessInput, current.unitSystem)
        val rafterSeatIn = parseMinorToInches(current.rafterSeatWidthInput, current.unitSystem)

        val trussSpanIn = parseMajorToInches(current.trussSpanInput, current.unitSystem)
        val trussLenIn = parseMajorToInches(current.trussLengthInput, current.unitSystem)
        val trussPitch12 = current.trussPitchPer12
        val trussOverhangIn = parseMinorToInches(current.trussOverhangInput, current.unitSystem)

        val spanPrimaryIn = if (current.spanInputMode == SpanInputMode.HALF_RUN) rafterSpanIn / 2.0 else rafterSpanIn

        _uiState.update { state ->
            val updated = state.copy(
                unitSystem = newUnit,
                pitchRiseInput = formatPitchRise(pitchPer12, newUnit),
                pitchRunInput = if (newUnit == UnitSystem.IMPERIAL) "12" else "10",
                rafterSpanPrimaryInput = formatMajorFromInches(spanPrimaryIn, newUnit),
                rafterPitchInput = formatPitchRise(rafterPitch12, newUnit),
                rafterOverhangInput = formatMinorFromInches(rafterOverhangIn, newUnit),
                rafterRidgeThicknessInput = formatMinorFromInches(rafterRidgeIn, newUnit),
                rafterSeatWidthInput = formatMinorFromInches(rafterSeatIn, newUnit),
                trussSpanInput = formatMajorFromInches(trussSpanIn, newUnit),
                trussLengthInput = formatMajorFromInches(trussLenIn, newUnit),
                trussPitchInput = formatPitchRise(trussPitch12, newUnit),
                trussOverhangInput = formatMinorFromInches(trussOverhangIn, newUnit)
            )
            recomputeAll(updated)
        }
        viewModelScope.launch { prefsRepository.setUnitSystem(newUnit) }
    }

    fun setThemePreference(pref: ThemePreference) {
        _uiState.update { it.copy(themePreference = pref) }
        viewModelScope.launch { prefsRepository.setThemePreference(pref) }
    }

    fun setFractionPrecision(precision: FractionPrecision) {
        _uiState.update { it.copy(fractionPrecision = precision) }
        viewModelScope.launch { prefsRepository.setFractionPrecision(precision) }
    }

    // --- Pitch tab actions ---
    fun setPitchMode(mode: PitchMode) {
        _uiState.update { it.copy(pitchMode = mode) }
    }

    fun setSensorEdge(edge: SensorEdge) {
        sensor.setEdge(edge)
        _uiState.update { it.copy(sensorEdge = edge, zeroOffsetDeg = 0.0) }
    }

    fun toggleSensorHold() {
        _uiState.update { state ->
            if (!state.isSensorHeld) {
                state.copy(
                    isSensorHeld = true,
                    heldSignedAngleDeg = state.sensorReading.signedAngleDegrees
                )
            } else {
                state.copy(isSensorHeld = false)
            }
        }
    }

    fun zeroSensor() {
        _uiState.update { state ->
            if (!state.sensorReading.hasLiveSample) return@update state
            state.copy(zeroOffsetDeg = state.sensorReading.signedAngleDegrees)
        }
    }

    fun clearZeroOffset() {
        _uiState.update { it.copy(zeroOffsetDeg = 0.0) }
    }

    fun updatePitchRise(raw: String) {
        val clean = sanitizeDecimal(raw)
        val rise = clean.toDoubleOrNull() ?: 0.0
        val run = _uiState.value.pitchRunInput.toDoubleOrNull()?.takeIf { it > 0.0 }
            ?: if (_uiState.value.unitSystem == UnitSystem.IMPERIAL) 12.0 else 10.0
        val res = RoofMath.calculatePitch(rise, run)
        _uiState.update {
            it.copy(
                pitchRiseInput = clean,
                pitchDegreesInput = trimNum(res.degrees),
                pitchGradeInput = trimNum(res.gradePercent),
                manualPitch = res
            )
        }
    }

    fun updatePitchRun(raw: String) {
        val clean = sanitizeDecimal(raw)
        val run = clean.toDoubleOrNull()?.takeIf { it > 0.0 }
            ?: if (_uiState.value.unitSystem == UnitSystem.IMPERIAL) 12.0 else 10.0
        val rise = _uiState.value.pitchRiseInput.toDoubleOrNull() ?: 0.0
        val res = RoofMath.calculatePitch(rise, run)
        _uiState.update {
            it.copy(
                pitchRunInput = clean,
                pitchDegreesInput = trimNum(res.degrees),
                pitchGradeInput = trimNum(res.gradePercent),
                manualPitch = res
            )
        }
    }

    fun updatePitchDegrees(raw: String) {
        val clean = sanitizeDecimal(raw)
        val deg = clean.toDoubleOrNull()?.coerceIn(0.0, 80.0) ?: 0.0
        val res = RoofMath.pitchFromDegrees(deg)
        val unit = _uiState.value.unitSystem
        _uiState.update {
            it.copy(
                pitchDegreesInput = clean,
                pitchRiseInput = formatPitchRise(res.pitchPer12, unit),
                pitchRunInput = if (unit == UnitSystem.IMPERIAL) "12" else "10",
                pitchGradeInput = trimNum(res.gradePercent),
                manualPitch = res
            )
        }
    }

    fun updatePitchGrade(raw: String) {
        val clean = sanitizeDecimal(raw)
        val grade = clean.toDoubleOrNull()?.coerceIn(0.0, 400.0) ?: 0.0
        val res = RoofMath.pitchFromGrade(grade)
        val unit = _uiState.value.unitSystem
        _uiState.update {
            it.copy(
                pitchGradeInput = clean,
                pitchRiseInput = formatPitchRise(res.pitchPer12, unit),
                pitchRunInput = if (unit == UnitSystem.IMPERIAL) "12" else "10",
                pitchDegreesInput = trimNum(res.degrees),
                manualPitch = res
            )
        }
    }

    fun selectPitchPreset(pitchPer12: Double) {
        val unit = _uiState.value.unitSystem
        val res = RoofMath.calculatePitch(pitchPer12, 12.0)
        _uiState.update {
            it.copy(
                pitchRiseInput = formatPitchRise(pitchPer12, unit),
                pitchRunInput = if (unit == UnitSystem.IMPERIAL) "12" else "10",
                pitchDegreesInput = trimNum(res.degrees),
                pitchGradeInput = trimNum(res.gradePercent),
                manualPitch = res
            )
        }
    }

    fun applyPitchToCalculators(pitchPer12: Double, navigateToRafter: Boolean = true) {
        val clamped = pitchPer12.coerceIn(0.25, 36.0)
        val res = RoofMath.calculatePitch(clamped, 12.0)
        _uiState.update { state ->
            val pitchStr = formatPitchRise(clamped, state.unitSystem)
            val updated = state.copy(
                pitchRiseInput = pitchStr,
                pitchRunInput = if (state.unitSystem == UnitSystem.IMPERIAL) "12" else "10",
                pitchDegreesInput = trimNum(res.degrees),
                pitchGradeInput = trimNum(res.gradePercent),
                manualPitch = res,
                rafterPitchInput = pitchStr,
                trussPitchInput = pitchStr,
                currentDestination = if (navigateToRafter) AppDestination.RAFTER else state.currentDestination,
                statusMessage = "Applied ${RoofMath.formatPitchRatio(clamped, state.unitSystem)} pitch to Rafter & Truss"
            )
            recomputeAll(updated)
        }
        viewModelScope.launch { prefsRepository.setLastPitch(clamped) }
    }

    fun consumeStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    // --- Rafter tab actions ---
    fun setRafterType(type: RafterType) {
        _uiState.update { it.copy(rafterType = type) }
    }

    fun setSpanInputMode(mode: SpanInputMode) {
        _uiState.update { state ->
            if (state.spanInputMode == mode) return@update state
            val oldVal = state.rafterSpanPrimaryInput.toDoubleOrNull() ?: 24.0
            val newVal = if (mode == SpanInputMode.HALF_RUN) oldVal / 2.0 else oldVal * 2.0
            recomputeAll(
                state.copy(
                    spanInputMode = mode,
                    rafterSpanPrimaryInput = trimNum(newVal)
                )
            )
        }
    }

    fun updateRafterSpan(raw: String) {
        _uiState.update { recomputeAll(it.copy(rafterSpanPrimaryInput = sanitizeDecimal(raw))) }
    }

    fun stepRafterSpan(deltaMajorUnits: Double) {
        val current = _uiState.value.rafterSpanPrimaryInput.toDoubleOrNull() ?: 20.0
        val next = (current + deltaMajorUnits).coerceIn(2.0, 120.0)
        _uiState.update { recomputeAll(it.copy(rafterSpanPrimaryInput = trimNum(next))) }
    }

    fun updateRafterPitch(raw: String) {
        _uiState.update { recomputeAll(it.copy(rafterPitchInput = sanitizeDecimal(raw))) }
    }

    fun selectRafterPitchPreset(pitchPer12: Double) {
        _uiState.update { state ->
            val pitchStr = formatPitchRise(pitchPer12, state.unitSystem)
            recomputeAll(state.copy(rafterPitchInput = pitchStr))
        }
    }

    fun updateRafterOverhang(raw: String) {
        _uiState.update { recomputeAll(it.copy(rafterOverhangInput = sanitizeDecimal(raw))) }
    }

    fun updateRafterRidgeThickness(raw: String) {
        _uiState.update { recomputeAll(it.copy(rafterRidgeThicknessInput = sanitizeDecimal(raw))) }
    }

    fun updateRafterSeatWidth(raw: String) {
        _uiState.update { recomputeAll(it.copy(rafterSeatWidthInput = sanitizeDecimal(raw))) }
    }

    fun setRafterLumberSize(size: LumberSize) {
        _uiState.update { recomputeAll(it.copy(rafterLumberSize = size)) }
    }

    // --- Truss tab actions ---
    fun setTrussStyle(style: TrussStyle) {
        _uiState.update { recomputeAll(it.copy(trussStyle = style)) }
    }

    fun setRoofGeometry(geometry: RoofGeometry) {
        _uiState.update {
            recomputeAll(
                it.copy(
                    roofGeometry = geometry,
                    trussWastePct = geometry.defaultWastePct
                )
            )
        }
    }

    fun updateTrussSpan(raw: String) {
        _uiState.update { recomputeAll(it.copy(trussSpanInput = sanitizeDecimal(raw))) }
    }

    fun updateTrussLength(raw: String) {
        _uiState.update { recomputeAll(it.copy(trussLengthInput = sanitizeDecimal(raw))) }
    }

    fun updateTrussPitch(raw: String) {
        _uiState.update { recomputeAll(it.copy(trussPitchInput = sanitizeDecimal(raw))) }
    }

    fun updateTrussOverhang(raw: String) {
        _uiState.update { recomputeAll(it.copy(trussOverhangInput = sanitizeDecimal(raw))) }
    }

    fun setTrussSpacingInches(spacingIn: Double) {
        _uiState.update { recomputeAll(it.copy(trussSpacingInches = spacingIn)) }
    }

    fun setTrussWastePct(pct: Int) {
        _uiState.update { recomputeAll(it.copy(trussWastePct = pct.coerceIn(0, 35))) }
    }

    fun setUnderlaymentType(type: UnderlaymentType) {
        _uiState.update { recomputeAll(it.copy(underlaymentType = type)) }
    }

    fun togglePricingInputs() {
        _uiState.update { it.copy(showPricingInputs = !it.showPricingInputs) }
    }

    fun updatePrice(transform: (MaterialPrices) -> MaterialPrices) {
        _uiState.update { recomputeAll(it.copy(prices = transform(it.prices))) }
    }

    // --- Internal recalculation & formatting ---
    private fun recomputeAll(state: ApexRoofUiState): ApexRoofUiState {
        val primaryIn = parseMajorToInches(state.rafterSpanPrimaryInput, state.unitSystem)
        val totalSpanIn = if (state.spanInputMode == SpanInputMode.HALF_RUN) primaryIn * 2.0 else primaryIn
        val rafterResult = RoofMath.calculateRafter(
            totalSpanInches = totalSpanIn,
            pitchPer12 = state.rafterPitchPer12,
            overhangInches = parseMinorToInches(state.rafterOverhangInput, state.unitSystem),
            ridgeThicknessInches = parseMinorToInches(state.rafterRidgeThicknessInput, state.unitSystem),
            seatWidthInches = parseMinorToInches(state.rafterSeatWidthInput, state.unitSystem),
            lumberSize = state.rafterLumberSize
        )

        val trussResult = RoofMath.calculateTruss(
            spanInches = parseMajorToInches(state.trussSpanInput, state.unitSystem),
            lengthInches = parseMajorToInches(state.trussLengthInput, state.unitSystem),
            pitchPer12 = state.trussPitchPer12,
            overhangInches = parseMinorToInches(state.trussOverhangInput, state.unitSystem),
            spacingInches = state.trussSpacingInches,
            trussStyle = state.trussStyle,
            roofGeometry = state.roofGeometry,
            wastePct = state.trussWastePct,
            underlaymentType = state.underlaymentType,
            prices = state.prices
        )

        return state.copy(
            rafterResult = rafterResult,
            trussResult = trussResult
        )
    }

    private fun parseMajorToInches(text: String, unit: UnitSystem): Double {
        val v = text.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        return if (unit == UnitSystem.IMPERIAL) RoofMath.feetToInches(v) else RoofMath.metersToInches(v)
    }

    private fun parseMinorToInches(text: String, unit: UnitSystem): Double {
        val v = text.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        return if (unit == UnitSystem.IMPERIAL) v else RoofMath.cmToInches(v)
    }

    private fun formatMajorFromInches(inches: Double, unit: UnitSystem): String {
        val v = if (unit == UnitSystem.IMPERIAL) inches / 12.0 else RoofMath.inchesToMeters(inches)
        return trimNum(v)
    }

    private fun formatMinorFromInches(inches: Double, unit: UnitSystem): String {
        val v = if (unit == UnitSystem.IMPERIAL) inches else RoofMath.inchesToCm(inches)
        return trimNum(v)
    }

    private fun formatPitchRise(pitchPer12: Double, unit: UnitSystem): String {
        val v = if (unit == UnitSystem.IMPERIAL) pitchPer12 else pitchPer12 * (10.0 / 12.0)
        return trimNum(v)
    }

    private fun sanitizeDecimal(raw: String): String {
        val filtered = raw.filter { it.isDigit() || it == '.' }
        val firstDot = filtered.indexOf('.')
        return if (firstDot == -1) filtered else {
            filtered.substring(0, firstDot + 1) + filtered.substring(firstDot + 1).replace(".", "")
        }
    }

    private fun trimNum(value: Double): String {
        val rounded = String.format(Locale.US, "%.1f", value)
        return if (rounded.endsWith(".0")) rounded.dropLast(2) else rounded
    }
}
