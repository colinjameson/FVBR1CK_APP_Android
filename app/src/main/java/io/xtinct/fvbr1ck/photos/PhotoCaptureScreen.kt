package io.xtinct.fvbr1ck.photos

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.xtinct.fvbr1ck.designsystem.HUDButton
import io.xtinct.fvbr1ck.designsystem.HUDStyle
import io.xtinct.fvbr1ck.designsystem.Theme

/**
 * Photo picker — lets the user pick up to 5 reference images, then attaches
 * a free-form fit note. Reads bytes back through [PhotoReader].
 */
@Composable
fun PhotoCaptureScreen(
    onContinue: (photos: List<ByteArray>, notes: String) -> Unit
) {
    val context = LocalContext.current
    val photos = remember { mutableStateListOf<ByteArray>() }
    var notes by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5)
    ) { uris: List<Uri> ->
        uris.forEach { uri ->
            if (photos.size < 5) {
                PhotoReader.readBytes(context, uri)?.let { photos.add(it) }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Theme.void)
            .padding(16.dp)
    ) {
        Text("REFERENCE PHOTOS", color = Theme.bone, fontSize = 22.sp)
        Spacer(Modifier.height(8.dp))
        Text(
            "${photos.size} / 5 selected",
            color = Theme.bone.copy(alpha = 0.7f), fontSize = 13.sp
        )
        Spacer(Modifier.height(16.dp))
        HUDButton(
            label = "Pick Photos",
            style = HUDStyle.Primary,
            onClick = {
                picker.launch(
                    androidx.activity.result.PickVisualMediaRequest(
                        ActivityResultContracts.PickVisualMedia.ImageOnly
                    )
                )
            }
        )
        Spacer(Modifier.height(24.dp))
        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Fit notes") },
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
        )
        Spacer(Modifier.weight(1f))
        HUDButton(
            label = "Continue to Checkout",
            style = HUDStyle.Primary,
            onClick = { onContinue(photos.toList(), notes) }
        )
    }
}
