package io.xtinct.fvbr1ck.wardrobe

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.xtinct.fvbr1ck.designsystem.Theme
import io.xtinct.fvbr1ck.models.Garment

@Composable
fun WardrobeScreen(
    garments: List<Garment>,
    savedLooks: List<io.xtinct.fvbr1ck.models.SavedLook>,
    onAddGarment: () -> Unit,
    onDeleteGarment: (Garment) -> Unit,
    onDeleteLook: (io.xtinct.fvbr1ck.models.SavedLook) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Theme.void)
            .padding(16.dp)
    ) {
        Text("WARDROBE", color = Theme.bone, fontSize = 22.sp)
        Spacer(Modifier.height(12.dp))
        Text("${garments.size} garments", color = Theme.bone.copy(alpha = 0.7f), fontSize = 13.sp)
        Spacer(Modifier.height(8.dp))
        Button(onClick = onAddGarment) { Text("Add Garment") }
        Spacer(Modifier.height(16.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(garments) { g ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Theme.carbon)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(g.name, color = Theme.bone, fontSize = 14.sp)
                        Text(
                            "${g.category.displayName} · ${g.fabricType.displayName} · ${g.colorName}",
                            color = Theme.bone.copy(alpha = 0.6f), fontSize = 11.sp
                        )
                    }
                    TextButton(onClick = { onDeleteGarment(g) }) {
                        Text("Delete", color = Theme.danger, fontSize = 12.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        Text("SAVED LOOKS", color = Theme.bone, fontSize = 18.sp)
        Spacer(Modifier.height(8.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(savedLooks) { look ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Theme.carbon)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(look.name, color = Theme.bone, fontSize = 14.sp)
                    TextButton(onClick = { onDeleteLook(look) }) {
                        Text("Delete", color = Theme.danger, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
