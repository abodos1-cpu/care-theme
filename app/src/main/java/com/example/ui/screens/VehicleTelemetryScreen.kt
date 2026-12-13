package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.preferences.SpeedometerSize
import com.example.data.preferences.SpeedometerStyle
import com.example.data.telemetry.ObdAdapterType
import com.example.ui.CockpitUiState
import com.example.ui.components.Car3DStudioCard
import com.example.ui.components.Obd2ConnectionCard
import com.example.ui.components.SpeedometerCard
import com.example.ui.components.ThermalGaugesCard
import com.example.ui.components.TpmsCard
import com.example.ui.theme.LocalCockpitAccent

@Composable
fun VehicleTelemetryScreen(
    state: CockpitUiState,
    isWide: Boolean,
    onSelectSpeedometerStyle: (SpeedometerStyle) -> Unit,
    onSelectSpeedometerSize: (SpeedometerSize) -> Unit,
    onToggleTireTest: () -> Unit,
    onSetCarOrientation: (Float, Float) -> Unit = { _, _ -> },
    onToggleObdAutoConnect: (Boolean) -> Unit = {},
    onSelectObdAdapterType: (ObdAdapterType) -> Unit = {},
    onOpenObdDevicePicker: () -> Unit = {},
    onAutoConnectObdNow: () -> Unit = {},
    onDisconnectObd: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val accent = LocalCockpitAccent.current
    val baseBarAccent = if (accent.hasCustomMiddleIcons) accent.middleIconColor else accent.primary
    val speedBarColor = remember(state.settings.speedometerBarColorPreset, baseBarAccent) {
        state.settings.speedometerBarColorPreset.resolveColor(baseBarAccent)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("vehicle_telemetry_screen"),
        contentPadding = PaddingValues(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "car_3d_studio") {
            Car3DStudioCard(
                vehicleName = state.settings.vehicleName,
                yawDeg = state.settings.carYawDeg,
                pitchDeg = state.settings.carPitchDeg,
                isWide = isWide,
                vehicleModelId = state.settings.selectedVehicleModelId,
                vehicleColorId = state.settings.selectedVehicleColorId,
                onOrientationChange = onSetCarOrientation
            )
        }

        item(key = "obd2_connection") {
            Obd2ConnectionCard(
                settings = state.settings,
                obdSnapshot = state.obdSnapshot,
                onToggleAutoConnect = onToggleObdAutoConnect,
                onSelectAdapterType = onSelectObdAdapterType,
                onOpenDevicePicker = onOpenObdDevicePicker,
                onAutoConnectNow = onAutoConnectObdNow,
                onDisconnect = onDisconnectObd
            )
        }

        if (isWide) {
            item(key = "wide_speedometer_and_gauges") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SpeedometerCard(
                        speedKmh = state.telemetry.speedKmh,
                        rpm = state.telemetry.rpm,
                        speedLimitKmh = state.settings.speedLimitKmh,
                        odometerKm = state.settings.odometerKm,
                        tripKm = state.settings.tripKm,
                        compassBearingDeg = state.telemetry.compassBearingDeg,
                        style = state.settings.speedometerStyle,
                        size = state.settings.speedometerSize,
                        barColor = speedBarColor,
                        onSelectStyle = onSelectSpeedometerStyle,
                        onSelectSize = onSelectSpeedometerSize,
                        modifier = Modifier.weight(1f)
                    )
                    Column(
                        modifier = Modifier.weight(1.1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ThermalGaugesCard(
                            engineTempC = state.telemetry.engineTempC,
                            gearboxTempC = state.telemetry.gearboxTempC,
                            batteryVolts = state.telemetry.batteryVolts,
                            fuelPercent = state.telemetry.fuelPercent,
                            engineCriticalTemp = state.settings.engineTempWarningC,
                            gearboxCriticalTemp = state.settings.gearboxTempWarningC,
                            isObdLiveEngine = state.telemetry.hasLiveEngineTemp,
                            isObdLiveGearbox = state.telemetry.hasLiveGearboxTemp
                        )
                        TpmsCard(
                            telemetry = state.telemetry,
                            unit = state.settings.tirePressureUnit,
                            alertLowPsi = state.settings.tirePressureAlertPsi,
                            onToggleTireTest = onToggleTireTest
                        )
                    }
                }
            }
        } else {
            item(key = "compact_speedometer") {
                SpeedometerCard(
                    speedKmh = state.telemetry.speedKmh,
                    rpm = state.telemetry.rpm,
                    speedLimitKmh = state.settings.speedLimitKmh,
                    odometerKm = state.settings.odometerKm,
                    tripKm = state.settings.tripKm,
                    compassBearingDeg = state.telemetry.compassBearingDeg,
                    style = state.settings.speedometerStyle,
                    size = state.settings.speedometerSize,
                    barColor = speedBarColor,
                    onSelectStyle = onSelectSpeedometerStyle,
                    onSelectSize = onSelectSpeedometerSize
                )
            }
            item(key = "compact_thermal_gauges") {
                ThermalGaugesCard(
                    engineTempC = state.telemetry.engineTempC,
                    gearboxTempC = state.telemetry.gearboxTempC,
                    batteryVolts = state.telemetry.batteryVolts,
                    fuelPercent = state.telemetry.fuelPercent,
                    engineCriticalTemp = state.settings.engineTempWarningC,
                    gearboxCriticalTemp = state.settings.gearboxTempWarningC,
                    isObdLiveEngine = state.telemetry.hasLiveEngineTemp,
                    isObdLiveGearbox = state.telemetry.hasLiveGearboxTemp
                )
            }
            item(key = "compact_tpms") {
                TpmsCard(
                    telemetry = state.telemetry,
                    unit = state.settings.tirePressureUnit,
                    alertLowPsi = state.settings.tirePressureAlertPsi,
                    onToggleTireTest = onToggleTireTest
                )
            }
        }
    }
}
