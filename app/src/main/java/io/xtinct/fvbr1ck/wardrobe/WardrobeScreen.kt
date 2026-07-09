package io.xtinct.fvbr1ck.wardrobe

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.xtinct.fvbr1ck.designsystem.Theme
import io.xtinct.fvbr1ck.models.FabricType
import io.xtinct.fvbr1ck.models.Garment
import io.xtinct.fvbr1ck.models.GarmentCategory
import io.xtinct.fvbr1ck.models.SavedLook

/**
 * Wardrobe view: lists every garment in the Room cache and every saved look.
 * Garments can be added inline (no camera) so designers can quickly seed
 * their closet with custom pieces. The avatar viewport still uses
 * [io.xtinct.fvbr1ck.models.Catalog.default] as a fallback when this is empty.
 */
@Composable
fun WardrobeScreen(
    garments: List<Garment>,
    savedLooks: List<SavedLook>,
    onAddGarment: (name: String, category: GarmentCategory, fabric: FabricType, colorHex: String, colorName: String) -> Unit,
    onDeleteGarment: (Garment) -> Unit,
    onDeleteLook: (SavedLook) -> Unit,
    onBack: () -> Unit
) {
    var showAdd by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Theme.void)
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) {
                Text("← BACK", color = Theme.violetGlow, fontSize = 12.sp)
            }
            Spacer(Modifier.weight(1f))
            Text("WARDROBE", color = Theme.bone, fontSize = 22.sp)
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.width(48.dp))
        }
        Spacer(Modifier.height(12.dp))

        Text(
            "${garments.size} garments · ${savedLooks.size} saved looks",
            color = Theme.bone.copy(alpha = 0.7f),
            fontSize = 13.sp
        )
        Spacer(Modifier.height(8.dp))

        Button(
            onClick = { showAdd = true },
            colors = ButtonDefaults.buttonColors(containerColor = Theme.violetGlow)
        ) {
            Text("+ ADD GARMENT", color = Theme.onyx, fontSize = 13.sp)
        }
        Spacer(Modifier.height(16.dp))

        if (garments.isEmpty()) {
            Text(
                "Your wardrobe is empty. Add pieces to start designing.",
                color = Theme.bone.copy(alpha = 0.5f),
                fontSize = 12.sp
            )
        } else {
            Column(
                modifier = Modifier.heightIn(max = 400.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                garments.forEach { g ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Theme.carbon)
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .background(parseColor(g.colorHex))
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(g.name, color = Theme.bone, fontSize = 14.sp)
                            Text(
                                "${g.category.displayName} · ${g.fabricType.displayName} · ${g.colorName}",
                                color = Theme.bone.copy(alpha = 0.6f),
                                fontSize = 11.sp
                            )
                        }
                        TextButton(onClick = { onDeleteGarment(g) }) {
                            Text("Delete", color = Theme.danger, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        Text("SAVED LOOKS", color = Theme.bone, fontSize = 18.sp)
        Spacer(Modifier.height(8.dp))

        if (savedLooks.isEmpty()) {
            Text(
                "No looks saved yet. Hit SAVE LOOK on the designer to keep one.",
                color = Theme.bone.copy(alpha = 0.5f),
                fontSize = 12.sp
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                savedLooks.forEach { look ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Theme.carbon)
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(look.name, color = Theme.bone, fontSize = 14.sp)
                            Text(
                                "${look.outfit.items.size} pieces",
                                color = Theme.bone.copy(alpha = 0.6f),
                                fontSize = 11.sp
                            )
                        }
                        TextButton(onClick = { onDeleteLook(look) }) {
                            Text("Delete", color = Theme.danger, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(40.dp))
    }

    if (showAdd) {
        AddGarmentDialog(
            onDismiss = { showAdd = false },
            onConfirm = { name, cat, fabric, hex, colorName ->
                onAddGarment(name, cat, fabric, hex, colorName)
                showAdd = false
            }
        )
    }
}

@Composable
private fun AddGarmentDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, GarmentCategory, FabricType, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(GarmentCategory.TOP) }
    var fabric by remember { mutableStateOf(FabricType.COTTON) }
    var colorHex by remember { mutableStateOf("#1f1f24") }
    var colorName by remember { mutableStateOf("Onyx") }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    if (name.isNotBlank()) onConfirm(name.trim(), category, fabric, colorHex, colorName)
                }
            ) { Text("ADD", color = Theme.violetGlow) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("CANCEL", color = Theme.bone) }
        },
        title = { Text("NEW GARMENT", color = Theme.bone) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name", color = Theme.bone.copy(alpha = 0.6f)) },
                    singleLine = true
                )
                Text("CATEGORY", color = Theme.bone.copy(alpha = 0.6f), fontSize = 11.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    GarmentCategory.values().forEach { c ->
                        TextButton(onClick = { category = c }) {
                            Text(
                                c.displayName.uppercase(),
                                color = if (c == category) Theme.violetGlow else Theme.bone,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
                Text("FABRIC", color = Theme.bone.copy(alpha = 0.6f), fontSize = 11.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    FabricType.values().forEach { f ->
                        TextButton(onClick = { fabric = f }) {
                            Text(
                                f.displayName.uppercase(),
                                color = if (f == fabric) Theme.violetGlow else Theme.bone,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
                Text("COLOR", color = Theme.bone.copy(alpha = 0.6f), fontSize = 11.sp)
                OutlinedTextField(
                    value = colorHex,
                    onValueChange = { colorHex = it },
                    label = { Text("#RRGGBB", color = Theme.bone.copy(alpha = 0.6f)) },
                    singleLine = true
                )
                OutlinedTextField(
                    value = colorName,
                    onValueChange = { colorName = it },
                    label = { Text("Color name", color = Theme.bone.copy(alpha = 0.6f)) },
                    singleLine = true
                )
            }
        }
    )
}

private fun parseColor(hex: String): Color {
    val clean = hex.removePrefix("#")
    return try {
        val v = clean.toLong(16)
        val r = ((v shr 16) and 0xFF).toInt()
        val g = ((v shr 8) and 0xFF).toInt()
        val b = (v and 0xFF).toInt()
        Color(0xFF shl 24 or (r shl 16) or (g shl 8) or b)
    } catch (_: NumberFormatException) {
        Color.Gray
    }
}
