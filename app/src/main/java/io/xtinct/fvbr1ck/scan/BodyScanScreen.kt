package io.xtinct.fvbr1ck.scan

import android.app.Activity
import android.content.Context
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import io.xtinct.fvbr1ck.designsystem.HUDButton
import io.xtinct.fvbr1ck.designsystem.HUDStyle
import io.xtinct.fvbr1ck.designsystem.StatusPill
import io.xtinct.fvbr1ck.designsystem.Theme
import io.xtinct.fvbr1ck.models.BodyMeasurements
import io.xtinct.fvbr1ck.models.LengthUnit

/**
 * Compose host for the Android body scan. Drives a [BodyScanCoordinator] via
 * StateFlow, paints a cyberpunk HUD on top of a CameraX preview.
 *
 * For devices that have ARCore + a depth sensor we would swap the
 * CameraX preview for the ARCore view; the rest of the UI is identical
 * because the coordinator exposes a single [BodyScanState] state model.
 */
@Composable
fun BodyScanScreen(
    activity: Activity,
    coordinator: BodyScanCoordinator,
    onComplete: (BodyMeasurements) -> Unit,
    onCancel: () -> Unit
) {
    val state by coordinator.state.collectAsState()
    val caps by coordinator.capabilities.collectAsState()
    var unit by remember { mutableStateOf(LengthUnit.CM) }

    LaunchedEffect(Unit) { coordinator.start(activity) }
    DisposableEffect(Unit) { onDispose { coordinator.stop() } }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        CameraXPreview(modifier = Modifier.fillMaxSize())

        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            TopHUD(
                depthReady = caps.depthSupported,
                state = state,
                onCancel = onCancel
            )
            Spacer(Modifier.weight(1f))
            BottomHUD(
                state = state,
                onDemo = { coordinator.commitDemoScan() }
            )
        }

        when (val s = state) {
            is BodyScanState.Done -> ScanResultsCard(
                measurements = s.measurements,
                unit = unit,
                onChangeUnit = { unit = it },
                onAccept = { onComplete(s.measurements) },
                onRescan = { coordinator.start(activity) }
            )
            is BodyScanState.Error -> ErrorOverlay(
                message = s.message,
                onCancel = onCancel,
                onDemo = { coordinator.commitDemoScan() }
            )
            else -> Unit
        }
    }
}

/**
 * CameraX preview — the always-on RGB feed. When ARCore depth is
 * available, the depth sampler piggybacks on the same image stream
 * to produce world-space point clouds.
 */
@Composable
private fun CameraXPreview(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            val previewView = PreviewView(ctx)
            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
            cameraProviderFuture.addListener({
                val provider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }
                try {
                    provider.unbindAll()
                    provider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview
                    )
                } catch (e: Exception) {
                    // Camera unavailable — the HUD still works for demo mode.
                }
            }, ContextCompat.getMainExecutor(ctx))
            previewView
        }
    )
}

@Composable
private fun TopHUD(
    depthReady: Boolean,
    state: BodyScanState,
    onCancel: () -> Unit
) {
    Row(verticalAlignment = Alignment.Top) {
        IconButton(onClick = onCancel) {
            Icon(Icons.Filled.Close, contentDescription = "Cancel", tint = Theme.bone)
        }
        Spacer(Modifier.weight(1f))
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.End
        ) {
            StatusPill(
                text = "DEPTH ${if (depthReady) "OK" else "OFF"}",
                color = if (depthReady) Theme.emerald else Theme.warning,
                icon = "◉"
            )
            StatusPill(
                text = "BODY ${if (state is BodyScanState.Capturing && state.progress > 0.1f) "LOCKED" else "SEEK"}",
                color = if (state is BodyScanState.Capturing) Theme.violetGlow else Theme.warning,
                icon = "◢"
            )
        }
    }
}

@Composable
private fun BottomHUD(
    state: BodyScanState,
    onDemo: () -> Unit
) {
    val status = when (state) {
        is BodyScanState.Idle -> "Awaiting body lock"
        is BodyScanState.Searching -> "Move 2 m back. Aim phone at the subject from head to ankles."
        is BodyScanState.Capturing ->
            "Capturing mesh · ${(state.progress * 100).toInt()}%"
        is BodyScanState.Done -> "Scan complete"
        is BodyScanState.Error -> "Scan error"
    }
    val progress = when (state) {
        is BodyScanState.Capturing -> state.progress
        is BodyScanState.Done -> 1f
        else -> 0f
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Theme.carbon.copy(alpha = 0.6f))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = status.uppercase(), color = Theme.bone, fontSize = 13.sp)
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
            HUDButton("Demo Scan", style = HUDStyle.Ghost, onClick = onDemo)
        }
    }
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
            .background(Theme.void.copy(alpha = 0.92f)),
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
            Text("Height: ${measurements.heightCM.format(unit)}", color = Theme.bone, fontSize = 14.sp)
            Text("Chest: ${measurements.chestCircumferenceCM.format(unit)}", color = Theme.bone, fontSize = 14.sp)
            Text("Waist: ${measurements.waistCircumferenceCM.format(unit)}", color = Theme.bone, fontSize = 14.sp)
            Text("Hip: ${measurements.hipCircumferenceCM.format(unit)}", color = Theme.bone, fontSize = 14.sp)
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
