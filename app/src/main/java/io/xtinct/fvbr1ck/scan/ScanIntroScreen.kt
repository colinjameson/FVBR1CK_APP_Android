package io.xtinct.fvbr1ck.scan

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Download
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.xtinct.fvbr1ck.designsystem.GridBackground
import io.xtinct.fvbr1ck.designsystem.HUDButton
import io.xtinct.fvbr1ck.designsystem.Theme

/**
 * Pre-scan briefing — explains what's about to happen, surfaces the
 * device's depth capability, and lets the user bail into demo mode.
 *
 * Compose equivalent of the SwiftUI `ScanIntroView`.
 */
@Composable
fun ScanIntroScreen(
    supportsBodyTracking: Boolean,
    supportsLiDAR: Boolean,
    onBeginScan: () -> Unit,
    onUseDemo: () -> Unit,
    onInstallArCore: () -> Unit = {}
) {
    Box(modifier = Modifier.fillMaxSize().background(Theme.void)) {
        GridBackground(spacing = 32, color = Theme.violet.copy(alpha = 0.10f))
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.spacedBy(28.dp)
        ) {
            Spacer(Modifier.height(32.dp))
            Header()
            Spacer(Modifier.height(8.dp))
            Steps()
            Spacer(Modifier.weight(1f))
            Actions(
                supportsBodyTracking = supportsBodyTracking,
                supportsLiDAR = supportsLiDAR,
                onBeginScan = onBeginScan,
                onUseDemo = onUseDemo,
                onInstallArCore = onInstallArCore
            )
        }
    }
}

@Composable
private fun Header() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        androidx.compose.material3.Text(
            text = "MODULE · 01",
            color = Theme.violetGlow,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
        androidx.compose.material3.Text(
            text = "Body\nDimension\nCapture",
            color = Theme.bone,
            fontSize = 44.sp,
            fontWeight = FontWeight.Black,
            lineHeight = 40.sp
        )
        androidx.compose.material3.Text(
            text = "Real-world measurements via Android ARCore + body tracking. No tape measure required.",
            color = Theme.bone.copy(alpha = 0.7f),
            fontSize = 14.sp
        )
    }
}

@Composable
private fun Steps() {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        StepRow("01", "Stand 2 m back", "Subject in t-shirt or fitted clothing")
        StepRow("02", "Aim head to ankles", "Phone held vertically, slow pan")
        StepRow("03", "Hold for ~4 seconds", "Mesh fills in; HUD locks onto joints")
        StepRow("04", "Save dimensions", "Auto-derives cm / in / size")
    }
}

@Composable
private fun StepRow(number: String, title: String, detail: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Theme.carbon)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top
    ) {
        androidx.compose.material3.Text(
            text = number,
            color = Theme.violetGlow,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(32.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            androidx.compose.material3.Text(
                text = title.uppercase(),
                color = Theme.bone,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            androidx.compose.material3.Text(
                text = detail,
                color = Theme.bone.copy(alpha = 0.6f),
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun Actions(
    supportsBodyTracking: Boolean,
    supportsLiDAR: Boolean,
    onBeginScan: () -> Unit,
    onUseDemo: () -> Unit,
    onInstallArCore: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HUDButton(
            label = "Install ARCore (3 MB)",
            icon = Icons.Filled.Download,
            style = io.xtinct.fvbr1ck.designsystem.HUDStyle.Secondary,
            modifier = Modifier.fillMaxWidth(),
            onClick = onInstallArCore
        )
        HUDButton(
            label = if (supportsBodyTracking) "Begin Scan" else "Try Scan (emulator → demo)",
            icon = Icons.Filled.ViewInAr,
            style = io.xtinct.fvbr1ck.designsystem.HUDStyle.Primary,
            modifier = Modifier.fillMaxWidth(),
            onClick = onBeginScan
        )
        if (!supportsBodyTracking) {
            androidx.compose.material3.Text(
                text = "No ARCore on this device — fall back to demo.",
                color = Theme.bone.copy(alpha = 0.6f),
                fontSize = 11.sp
            )
        }
        HUDButton(
            label = "Use Demo Dimensions",
            icon = Icons.Filled.AutoFixHigh,
            style = io.xtinct.fvbr1ck.designsystem.HUDStyle.Ghost,
            modifier = Modifier.fillMaxWidth(),
            onClick = onUseDemo
        )
    }
}
