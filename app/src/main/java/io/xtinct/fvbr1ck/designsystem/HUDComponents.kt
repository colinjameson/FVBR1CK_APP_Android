package io.xtinct.fvbr1ck.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

/**
 * HUD primitives. Mirrors `HUDComponents.swift`.
 *
 * Status pill — small rounded rectangle with icon + monospace text.
 * HUD button — primary / secondary / ghost style.
 * Corner brackets — decorative L-brackets for framing panels.
 */

/* ── Status Pill ───────────────────────────────────────────────────── */

@Composable
fun StatusPill(
    text: String,
    color: Color = Theme.bone,
    icon: String? = null,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .background(Color.Black.copy(alpha = 0.55f))
            .border(0.5.dp, color.copy(alpha = 0.6f))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(10.dp)
            )
        }
        Text(
            text = text.uppercase(),
            style = HUDFont.monoXS,
            color = color,
            modifier = Modifier.padding(start = if (icon != null) 4.dp else 0.dp)
        )
    }
}

/* ── HUD Button ────────────────────────────────────────────────────── */

enum class HUDButtonStyle { Primary, Secondary, Ghost }
typealias HUDStyle = HUDButtonStyle

@Composable
fun HUDButton(
    label: String,
    icon: ImageVector? = null,
    style: HUDButtonStyle = HUDButtonStyle.Primary,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val brush = when (style) {
        HUDButtonStyle.Primary -> Brush.horizontalGradient(
            listOf(Theme.violet, Theme.violetDeep)
        )
        HUDButtonStyle.Secondary -> Brush.horizontalGradient(
            listOf(Theme.carbon, Theme.graphite)
        )
        HUDButtonStyle.Ghost -> Brush.horizontalGradient(
            listOf(Color.Transparent, Color.Transparent)
        )
    }
    val borderColor = when (style) {
        HUDButtonStyle.Primary -> Theme.violetGlow
        HUDButtonStyle.Secondary -> Theme.bone.copy(alpha = 0.5f)
        HUDButtonStyle.Ghost -> Theme.bone.copy(alpha = 0.4f)
    }

    Button(
        onClick = onClick,
        modifier = modifier
            .background(brush)
            .border(0.5.dp, borderColor),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = Theme.bone
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Theme.bone,
                    modifier = Modifier.size(14.dp)
                )
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.size(6.dp))
            }
            Text(label.uppercase(), style = HUDFont.label)
        }
    }
}

/* ── Corner Brackets ───────────────────────────────────────────────── */

@Composable
fun CornerBrackets(
    color: Color = Theme.violetGlow.copy(alpha = 0.7f),
    length: Float = 18f,
    thickness: Float = 1.5f,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .drawBehind {
                val s = size
                val l = length
                val t = thickness
                drawLine(color, Offset(0f, 0f), Offset(l, 0f), t)
                drawLine(color, Offset(0f, 0f), Offset(0f, l), t)
                drawLine(color, Offset(s.width, 0f), Offset(s.width - l, 0f), t)
                drawLine(color, Offset(s.width, 0f), Offset(s.width, l), t)
                drawLine(color, Offset(0f, s.height), Offset(l, s.height), t)
                drawLine(color, Offset(0f, s.height), Offset(0f, s.height - l), t)
                drawLine(color, Offset(s.width, s.height), Offset(s.width - l, s.height), t)
                drawLine(color, Offset(s.width, s.height), Offset(s.width, s.height - l), t)
            }
    )
}

/* ── Grid Background ───────────────────────────────────────────────── */

@Composable
fun GridBackground(
    spacing: Int = 32,
    color: Color = Theme.violet.copy(alpha = 0.10f),
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .drawBehind {
                val s = size
                var x = 0f
                while (x < s.width) {
                    drawLine(color, Offset(x, 0f), Offset(x, s.height), 0.5f)
                    x += spacing
                }
                var y = 0f
                while (y < s.height) {
                    drawLine(color, Offset(0f, y), Offset(s.width, y), 0.5f)
                    y += spacing
                }
            }
    )
}
