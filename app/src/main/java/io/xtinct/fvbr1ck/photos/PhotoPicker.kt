package io.xtinct.fvbr1ck.photos

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember

/**
 * Thin wrapper around `PickMultipleVisualMedia` — equivalent to the iOS
 * `PhotosPicker` with selectionLimit = 5.
 */
@Composable
fun rememberPhotoPicker(max: Int = 5): PhotoPickerState {
    val uris = remember { mutableStateListOf<Uri>() }
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = max)
    ) { result ->
        uris.clear()
        uris.addAll(result.take(max))
    }
    return remember(launcher, uris) {
        PhotoPickerState(
            uris = uris,
            launch = {
                launcher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            }
        )
    }
}

class PhotoPickerState(
    val uris: List<Uri>,
    val launch: () -> Unit
)
