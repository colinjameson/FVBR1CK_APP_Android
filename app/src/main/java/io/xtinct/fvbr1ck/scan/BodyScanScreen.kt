package io.xtinct.fvbr1ck.scan

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.xtinct.fvbr1ck.designsystem.HUDButton
import io.xtinct.fvbr1ck.designsystem.HUDStyle
import io.xtinct.fvbr1ck.designsystem.StatusPill
import io.xtinct.fvbr1ck.designsystem.Theme
import io.xtinct.fvbr1ck.models.BodyMeasurements
import io.xtinct.fvbr1ck.models.LengthUnit

/**
 * Compose host for the AR body scan. Drives a [BodyScanCoordinator] via
 * coroutine state, paints a cyberpunk HUD on top of the camera feed.
 *
 * The `cameraSurface` is left as a Composable lambda so the actual ARCore
 * view can be plugged in by the host (see `MainActivity`).
 */
@Composable
fun BodyScanScreen(
    coordinator: BodyScanCoordinator,
    cameraSurface: @Composable () -> Unit,
    onComplete: (BodyMeasurements) -> Unit,
    onCancel: () -> Unit
) {
    val phase by coordinator.phase.collectAsState()
    var unit by remember { mutableStateOf(LengthUnit.CM) }

    LaunchedEffect(Unit) { coordinator.start() }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        cameraSurface()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            TopHUD(
                supportsLiDAR = coordinator.supportsLiDAR.value,
                jointsReady = coordinator.jointsReady.value,
                bodyDistanceM = coordinator.bodyDistanceM.value,
                meshAnchorCount = coordinator.meshAnchorCount.value,
                onCancel = {
                    coordinator.stop()
                    onCancel()
                }
            )
            Spacer(Modifier.weight(1f))
            BottomHUD(
                statusText = coordinator.statusText.value,
                progress = progressOf(phase),
                onDemo = { coordinator.commitDemoScan() }
            )
        }

        val current = phase
        if (current is BodyScanState.Done) {
            ScanResultsCard(
                measurements = current.measurements,
                unit = unit,
                onChangeUnit = { unit = it },
                onAccept = { onComplete(current.measurements) },
                onRescan = { coordinator.start() }
            )
        }
        if (current is BodyScanState.Error) {
            ErrorOverlay(
                message = current.message,
                onCancel = onCancel,
                onDemo = { coordinator.commitDemoScan() }
            )
        }
    }
}

@Composable
private fun TopHUD(
    supportsLiDAR: Boolean,
    jointsReady: Boolean,
    bodyDistanceM: Float,
    meshAnchorCount: Int,
    onCancel: () -> Unit
) {
    Row(verticalAlignment = Alignment.Top) {
        IconButton(onClick = onCancel) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Cancel",
                tint = Theme.bone
            )
        }
        Spacer(Modifier.weight(1f))
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.End
        ) {
            StatusPill(
                text = "LiDAR ${if (supportsLiDAR) "OK" else "OFF"}",
                color = if (supportsLiDAR) Theme.emerald else Theme.warning,
                icon = "📡"
            )
            StatusPill(
                text = "BODY ${if (jointsReady) "LOCKED" else "SEEK"}",
                color = if (jointsReady) Theme.violetGlow else Theme.warning,
                icon = "🚶"
            )
            StatusPill(
                text = "RANGE %.1fm".format(bodyDistanceM),
                color = Theme.bone,
                icon = "↔"
            )
            StatusPill(
                text = "MESH $meshAnchorCount",
                color = Theme.bone,
                icon = "▦"
            )
        }
    }
}

@Composable
private fun BottomHUD(
    statusText: String,
    progress: Float,
    onDemo: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Theme.carbon.copy(alpha = 0.6f))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = statusText.uppercase(), color = Theme.bone, fontSize = 13.sp)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.weight(1f),
                color = Theme.violetGlow,
                trackColor = Theme.carbon
            )
            HUDButton(
                label = "Demo Scan",
                style = HUDStyle.Ghost,
                onClick = onDemo
            )
        }
    }
}

private fun progressOf(state: BodyScanState): Float = when (state) {
    is BodyScanState.Capturing -> state.progress.toFloat()
    is BodyScanState.Done -> 1f
    else -> 0f
}

@Composable
private fun ScanResultsCard(
    measurements: BodyMeasurements,
    unit: LengthUnit,
    onChangeUnit: (LengthUnit) -> Unit,
    onAccept: () -> Unit,
    onRescan: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Theme.void.copy(alpha = 0.9f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .padding(24.dp)
                .background(Theme.carbon)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("SCAN COMPLETE", color = Theme.bone, fontSize = 18.sp)
            Text(
                "Height: ${measurements.heightCM.format(unit)}",
                color = Theme.bone, fontSize = 14.sp
            )
            Text(
                "Chest: ${measurements.chestCircumferenceCM.format(unit)}",
                color = Theme.bone, fontSize = 14.sp
            )
            Text(
                "Waist: ${measurements.waistCircumferenceCM.format(unit)}",
                color = Theme.bone, fontSize = 14.sp
            )
            Text(
                "Hip: ${measurements.hipCircumferenceCM.format(unit)}",
                color = Theme.bone, fontSize = 14.sp
            )
            Text(
                "Size: ${measurements.derivedSize}    Confidence: ${"%.0f".format(measurements.confidence * 100)}%",
                color = Theme.violetGlow, fontSize = 14.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LengthUnit.values().forEach { u ->
                    TextButton(onClick = { onChangeUnit(u) }) {
                        Text(
                            text = if (u == unit) "[${u.label}]" else u.label,
                            color = if (u == unit) Theme.violetGlow else Theme.bone
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                HUDButton("Rescan", style = HUDStyle.Ghost, onClick = onRescan)
                HUDButton("Accept", style = HUDStyle.Primary, onClick = onAccept)
            }
        }
    }
}

@Composable
private fun ErrorOverlay(
    message: String,
    onCancel: () -> Unit,
    onDemo: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Theme.void.copy(alpha = 0.85f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(24.dp)
        ) {
            Text("SCAN FAILED", color = Theme.bone, fontSize = 22.sp)
            Text(message, color = Theme.bone.copy(alpha = 0.8f), fontSize = 14.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                HUDButton("Cancel", style = HUDStyle.Ghost, onClick = onCancel)
                HUDButton("Demo Scan", style = HUDStyle.Primary, onClick = onDemo)
            }
        }
    }
}

private fun Double.format(unit: LengthUnit, precision: Int = 1): String {
    val value = if (unit == LengthUnit.CM) this else this / 2.54
    return "%.${precision}f %s".format(value, unit.label)
}
