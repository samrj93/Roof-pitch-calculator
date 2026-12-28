package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Architecture
import androidx.compose.material.icons.outlined.Carpenter
import androidx.compose.material.icons.outlined.Foundation
import androidx.compose.material.icons.rounded.Architecture
import androidx.compose.material.icons.rounded.Carpenter
import androidx.compose.material.icons.rounded.Foundation
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AppDestination
import com.example.ui.components.SettingsBottomSheet
import com.example.ui.screens.PitchScreen
import com.example.ui.screens.RafterScreen
import com.example.ui.screens.TrussScreen
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.TabularSmallStyle
import com.example.ui.viewmodel.ApexRoofUiState
import com.example.ui.viewmodel.ApexRoofViewModel

private data class NavItem(
    val destination: AppDestination,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val NAV_ITEMS = listOf(
    NavItem(AppDestination.PITCH, Icons.Rounded.Architecture, Icons.Outlined.Architecture),
    NavItem(AppDestination.RAFTER, Icons.Rounded.Carpenter, Icons.Outlined.Carpenter),
    NavItem(AppDestination.TRUSS, Icons.Rounded.Foundation, Icons.Outlined.Foundation)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApexRoofApp(viewModel: ApexRoofViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.statusMessage) {
        state.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeStatusMessage()
        }
    }

    if (state.currentDestination != AppDestination.PITCH) {
        BackHandler {
            viewModel.navigateTo(AppDestination.PITCH)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 840.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                ApexTopBar(
                    state = state,
                    onToggleUnit = viewModel::toggleUnitSystem,
                    onOpenSettings = { viewModel.setSettingsSheetVisible(true) }
                )
            },
            bottomBar = {
                if (!isExpanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface)
                    ) {
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            NAV_ITEMS.forEach { item ->
                                val selected = state.currentDestination == item.destination
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.navigateTo(item.destination) },
                                    modifier = Modifier.testTag("nav_${item.destination.name.lowercase()}"),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.destination.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = item.destination.label,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = DisplayFontFamily,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isExpanded) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        Spacer(Modifier.height(16.dp))
                        NAV_ITEMS.forEach { item ->
                            val selected = state.currentDestination == item.destination
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.navigateTo(item.destination) },
                                modifier = Modifier.testTag("rail_${item.destination.name.lowercase()}"),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.destination.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = item.destination.label,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(1.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant)
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Crossfade(
                        targetState = state.currentDestination,
                        label = "destination_crossfade",
                        modifier = Modifier
                            .fillMaxHeight()
                            .widthIn(max = 720.dp)
                    ) { dest ->
                        when (dest) {
                            AppDestination.PITCH -> PitchScreen(
                                state = state,
                                onModeChange = viewModel::setPitchMode,
                                onEdgeChange = viewModel::setSensorEdge,
                                onToggleHold = viewModel::toggleSensorHold,
                                onZero = viewModel::zeroSensor,
                                onClearZero = viewModel::clearZeroOffset,
                                onStartSensor = viewModel::startSensor,
                                onStopSensor = viewModel::stopSensor,
                                onRiseChange = viewModel::updatePitchRise,
                                onRunChange = viewModel::updatePitchRun,
                                onDegreesChange = viewModel::updatePitchDegrees,
                                onGradeChange = viewModel::updatePitchGrade,
                                onSelectPreset = viewModel::selectPitchPreset,
                                onApplyPitch = { pitch -> viewModel.applyPitchToCalculators(pitch, navigateToRafter = true) }
                            )
                            AppDestination.RAFTER -> RafterScreen(
                                state = state,
                                onRafterTypeChange = viewModel::setRafterType,
                                onSpanModeChange = viewModel::setSpanInputMode,
                                onSpanChange = viewModel::updateRafterSpan,
                                onPitchChange = viewModel::updateRafterPitch,
                                onSelectPitchPreset = viewModel::selectRafterPitchPreset,
                                onOverhangChange = viewModel::updateRafterOverhang,
                                onRidgeThicknessChange = viewModel::updateRafterRidgeThickness,
                                onSeatWidthChange = viewModel::updateRafterSeatWidth,
                                onLumberSizeChange = viewModel::setRafterLumberSize
                            )
                            AppDestination.TRUSS -> TrussScreen(
                                state = state,
                                onStyleChange = viewModel::setTrussStyle,
                                onGeometryChange = viewModel::setRoofGeometry,
                                onSpanChange = viewModel::updateTrussSpan,
                                onLengthChange = viewModel::updateTrussLength,
                                onPitchChange = viewModel::updateTrussPitch,
                                onOverhangChange = viewModel::updateTrussOverhang,
                                onSpacingChange = viewModel::setTrussSpacingInches,
                                onWasteChange = viewModel::setTrussWastePct,
                                onUnderlaymentChange = viewModel::setUnderlaymentType,
                                onTogglePricing = viewModel::togglePricingInputs,
                                onPriceChange = viewModel::updatePrice
                            )
                        }
                    }
                }
            }
        }
    }

    if (state.showSettingsSheet) {
        SettingsBottomSheet(
            unitSystem = state.unitSystem,
            themePreference = state.themePreference,
            fractionPrecision = state.fractionPrecision,
            onUnitChange = viewModel::setUnitSystem,
            onThemeChange = viewModel::setThemePreference,
            onPrecisionChange = viewModel::setFractionPrecision,
            onDismiss = { viewModel.setSettingsSheetVisible(false) }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ApexTopBar(
    state: ApexRoofUiState,
    onToggleUnit: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Column {
        TopAppBar(
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
                titleContentColor = MaterialTheme.colorScheme.onSurface
            ),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Architecture,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "APEX ROOF",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = when (state.currentDestination) {
                                AppDestination.PITCH -> "Pitch & Slope Meter"
                                AppDestination.RAFTER -> "Rafter Cut Calculator"
                                AppDestination.TRUSS -> "Truss & Material Estimator"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            actions = {
                Surface(
                    onClick = onToggleUnit,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .padding(end = 4.dp)
                        .testTag("quick_unit_toggle"),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = state.unitSystem.shortLabel,
                            style = TabularSmallStyle.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("open_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Units and Preferences",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        )
        HorizontalDivider(
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant
        )
    }
}
