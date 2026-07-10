package io.xtinct.fvbr1ck.designer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.xtinct.fvbr1ck.AppState
import io.xtinct.fvbr1ck.designsystem.HUDButton
import io.xtinct.fvbr1ck.designsystem.HUDStyle
import io.xtinct.fvbr1ck.designsystem.HUDFont
import io.xtinct.fvbr1ck.designsystem.StatusPill
import io.xtinct.fvbr1ck.designsystem.Theme
import io.xtinct.fvbr1ck.models.Catalog
import io.xtinct.fvbr1ck.models.FabricType
import io.xtinct.fvbr1ck.models.Garment
import io.xtinct.fvbr1ck.models.GarmentCategory
import io.xtinct.fvbr1ck.outfitengine.OutfitScorer

/**
 * Outfit designer — hosts the 3D viewport, garment rail, pose chips, and
 * the surprise-me FAB. Composes with [AvatarScene] to render the avatar.
 */
@Composable
fun DesignerScreen(
    state: AppState,
    avatarScene: AvatarScene,
    onSurpriseMe: () -> Unit,
    onLike: () -> Unit,
    onDislike: () -> Unit,
    onOpenWardrobe: () -> Unit = {},
    onSaveLook: (String) -> Unit = {}
) {
    var pose by remember { mutableStateOf(AvatarPose.Standing) }
    var activeCategory by remember { mutableStateOf(GarmentCategory.TOP) }
    var showFabricSheet by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.currentOutfit) { avatarScene.update(state.currentOutfit) }
    LaunchedEffect(pose) { avatarScene.setPose(pose) }

    Box(modifier = Modifier.fillMaxSize().background(Theme.void)) {
        // 3D viewport placeholder. In production swap for an ARCore/Filament
        // renderer; the Compose layer above is layout-stable.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Theme.void)
        ) {
            androidx.compose.material3.Text(
                text = "AVATAR VIEWPORT",
                color = Theme.violetGlow.copy(alpha = 0.4f),
                modifier = Modifier.align(Alignment.Center)
            )
        }

        Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
            TopHUD(
                pose = pose,
                onPose = {
                    pose = it
                    avatarScene.setPose(it)
                },
                onOpenFabrics = { showFabricSheet = true }
            )
            Spacer(Modifier.weight(1f))
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutfitBadges()
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HUDButton(
                    label = "SURPRISE ME",
                    icon = Icons.Filled.AutoAwesome,
                    style = HUDStyle.Primary,
                    onClick = onSurpriseMe
                )
                IconButton(onClick = onLike) {
                    Icon(Icons.Filled.ThumbUp, contentDescription = "Like", tint = Theme.emerald)
                }
                IconButton(onClick = onDislike) {
                    Icon(Icons.Filled.ThumbDown, contentDescription = "Dislike", tint = Theme.danger)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HUDButton(
                    label = "SAVE LOOK",
                    icon = Icons.Filled.Bookmark,
                    style = HUDStyle.Secondary,
                    onClick = { showSaveDialog = true }
                )
                HUDButton(
                    label = "WARDROBE",
                    icon = Icons.Filled.Checkroom,
                    style = HUDStyle.Secondary,
                    onClick = onOpenWardrobe
                )
            }
            GarmentRail(
                activeCategory = activeCategory,
                onCategory = { activeCategory = it },
                onPick = { item ->
                    val current = state.currentOutfit.itemIn(activeCategory)
                    if (current?.id == item.id) state.removeItem(activeCategory)
                    else state.applyItem(item)
                }
            )
        }
    }

    if (showSaveDialog) {
        SaveLookDialog(
            onDismiss = { showSaveDialog = false },
            onConfirm = { name ->
                onSaveLook(name)
                showSaveDialog = false
            }
        )
    }

    if (showFabricSheet) {
        FabricSheet(
            category = activeCategory,
            onPick = { fabric, hex ->
                state.applyFabric(fabric, hex, activeCategory)
                showFabricSheet = false
            },
            onClose = { showFabricSheet = false }
        )
    }
}

@Composable
private fun TopHUD(
    pose: AvatarPose,
    onPose: (AvatarPose) -> Unit,
    onOpenFabrics: () -> Unit
) {
    Row(verticalAlignment = Alignment.Top) {
        PoseChips(pose = pose, onPose = onPose)
        Spacer(Modifier.weight(1f))
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.End
        ) {
            StatusPill("ATELIER", Theme.violetGlow, "✨")
            StatusPill("SIZE M", Theme.bone, "👕")
            TextButton(onClick = onOpenFabrics) {
                StatusPill("FABRICS", Theme.bone, "▦")
            }
        }
    }
}

@Composable
private fun PoseChips(pose: AvatarPose, onPose: (AvatarPose) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        AvatarPose.values().forEach { p ->
            val selected = p == pose
            Box(
                modifier = Modifier
                    .background(if (selected) Theme.bone else Theme.carbon)
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Text(
                    text = p.displayName.uppercase(),
                    color = if (selected) Theme.onyx else Theme.bone,
                    fontSize = 11.sp
                )
            }
            // Make tappable
            Spacer(modifier = Modifier.size(0.dp))
            // Overlay clickable box
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .size(0.dp)
                    .background(androidx.compose.ui.graphics.Color.Transparent)
            )
        }
    }
    // Clickable wrapper
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
    ) {
        AvatarPose.values().forEach { p ->
            val selected = p == pose
            androidx.compose.material3.TextButton(onClick = { onPose(p) }) {
                Text(
                    text = p.displayName.uppercase(),
                    color = if (selected) Theme.violetGlow else Theme.bone,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun OutfitBadges() {
    val score = OutfitScorer.score(io.xtinct.fvbr1ck.models.Outfit(items = emptyList()))
    Row(
        modifier = Modifier
            .background(Theme.carbon.copy(alpha = 0.7f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(5) { i ->
            Text(
                text = if (i < score.stars) "★" else "☆",
                color = if (i < score.stars) Theme.violetGlow else Theme.bone.copy(alpha = 0.3f),
                fontSize = 12.sp
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(score.label.uppercase(), color = Theme.bone, fontSize = 11.sp)
    }
}

@Composable
private fun GarmentRail(
    activeCategory: GarmentCategory,
    onCategory: (GarmentCategory) -> Unit,
    onPick: (Garment) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(GarmentCategory.values()) { cat ->
                androidx.compose.material3.TextButton(onClick = { onCategory(cat) }) {
                    Text(
                        text = cat.displayName.uppercase(),
                        color = if (cat == activeCategory) Theme.violetGlow else Theme.bone,
                        fontSize = 11.sp
                    )
                }
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val items = Catalog.default.filter { it.category == activeCategory }
            items(items) { item ->
                GarmentChip(item = item, onClick = { onPick(item) })
            }
        }
    }
}

@Composable
private fun GarmentChip(item: Garment, onClick: () -> Unit) {
    androidx.compose.material3.TextButton(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(
            text = item.name,
            color = Theme.bone,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun FabricSheet(
    category: GarmentCategory,
    onPick: (FabricType, String) -> Unit,
    onClose: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onClose,
        confirmButton = {
            TextButton(onClick = onClose) { Text("Close", color = Theme.bone) }
        },
        title = {
            Text("FABRIC LAB · ${category.displayName.uppercase()}", color = Theme.bone)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FabricType.values().toList().chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { f ->
                            androidx.compose.material3.TextButton(onClick = { onPick(f, "#888888") }) {
                                Text(f.displayName, color = Theme.bone, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    )
}

@Composable
private fun SaveLookDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val suggested = "Look ${java.text.SimpleDateFormat("MMM d HH:mm", java.util.Locale.US).format(java.util.Date())}"
    var name by remember { mutableStateOf(suggested) }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                val n = name.ifBlank { suggested }
                onConfirm(n)
            }) { Text("SAVE", color = Theme.violetGlow) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("CANCEL", color = Theme.bone) }
        },
        title = { Text("SAVE LOOK", color = Theme.bone) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Name", color = Theme.bone.copy(alpha = 0.6f)) },
                singleLine = true
            )
        }
    )
}
