package io.xtinct.fvbr1ck.checkout

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.xtinct.fvbr1ck.designsystem.HUDButton
import io.xtinct.fvbr1ck.designsystem.HUDStyle
import io.xtinct.fvbr1ck.designsystem.Theme

@Composable
fun CheckoutScreen(
    outfit: io.xtinct.fvbr1ck.models.Outfit,
    photos: List<ByteArray>,
    notes: String,
    onPlaceOrder: (Order) -> Unit
) {
    var method by remember { mutableStateOf(PaymentMethod.ELECTRONIC_TRANSFER) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Theme.void)
            .padding(16.dp)
    ) {
        Text("CHECKOUT", color = Theme.bone, fontSize = 22.sp)
        Spacer(Modifier.height(12.dp))
        Text("OUTFIT", color = Theme.violetGlow, fontSize = 14.sp)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            items(outfit.items) { item ->
                Text(
                    "· ${item.name}  (${item.colorName}, ${item.fabricType.displayName})",
                    color = Theme.bone, fontSize = 12.sp
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("PAYMENT METHOD", color = Theme.violetGlow, fontSize = 14.sp)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            PaymentMethod.values().forEach { m ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (m == method) Theme.violetDeep else Theme.carbon)
                        .padding(12.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    RadioButton(selected = m == method, onClick = { method = m })
                    Spacer(Modifier.width(8.dp))
                    Text(m.displayName, color = Theme.bone, fontSize = 13.sp)
                }
            }
        }
        if (method == PaymentMethod.CREDIT_CARD) {
            Spacer(Modifier.height(8.dp))
            Text(
                "110% restocking fee applies to credit card returns.",
                color = Theme.danger, fontSize = 12.sp
            )
        }
        Spacer(Modifier.height(16.dp))
        Text("PHOTOS: ${photos.size} / 5", color = Theme.bone.copy(alpha = 0.7f), fontSize = 12.sp)
        Text("NOTES: $notes", color = Theme.bone.copy(alpha = 0.7f), fontSize = 12.sp)
        Spacer(Modifier.weight(1f))
        HUDButton(
            label = "Place Order",
            style = HUDStyle.Primary,
            onClick = {
                onPlaceOrder(
                    Order(
                        outfit = outfit,
                        paymentMethod = method,
                        photoUris = emptyList(),
                        fitNotes = notes
                    )
                )
            }
        )
    }
}

@Composable
fun OrderConfirmationScreen(order: Order) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Theme.void)
            .padding(24.dp)
    ) {
        Text("ORDER PLACED", color = Theme.emerald, fontSize = 22.sp)
        Spacer(Modifier.height(16.dp))
        Text("Order #${order.id}", color = Theme.bone, fontSize = 16.sp)
        Spacer(Modifier.height(8.dp))
        Text("Payment: ${order.paymentMethod.displayName}", color = Theme.bone, fontSize = 14.sp)
        Spacer(Modifier.height(8.dp))
        Text("Items: ${order.outfit.items.size}", color = Theme.bone, fontSize = 14.sp)
    }
}
