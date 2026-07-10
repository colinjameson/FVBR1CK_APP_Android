package io.xtinct.fvbr1ck

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import io.xtinct.fvbr1ck.designsystem.Theme
import io.xtinct.fvbr1ck.designer.AvatarScene
import io.xtinct.fvbr1ck.designer.DesignerScreen
import io.xtinct.fvbr1ck.models.BodyMeasurements
import io.xtinct.fvbr1ck.scan.ScanIntroScreen
import io.xtinct.fvbr1ck.wardrobe.WardrobeScreen
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            setContent { App() }
        } catch (t: Throwable) {
            Log.e("FVBR1CK", "App failed to start", t)
            // Fallback UI so the process doesn't die silently.
            setContent { FatalErrorScreen(t) }
        }
    }
}

private enum class Destination { INTRO, DESIGNER, WARDROBE }

@Composable
private fun App() {
    val scope = rememberCoroutineScope()
    val app = remember { AppState(Fvbr1ckApplication.instance.wardrobe, scope) }
    var dest by remember {
        mutableStateOf(
            if (app.measurements == null) Destination.INTRO else Destination.DESIGNER
        )
    }
    val garments by app.wardrobe.garments.collectAsState()
    val savedLooks by app.wardrobe.savedLooks.collectAsState()
    val context = LocalContext.current

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize().background(Theme.void)) {
            when (dest) {
                Destination.INTRO -> ScanIntroScreen(
                    supportsBodyTracking = true,
                    supportsLiDAR = false,
                    onBeginScan = {
                        // No real ARCore session — the emulator can't
                        // host a depth capture. Fall straight through
                        // to the designer with demo dimensions.
                        app.setMeasurementsIfAbsent(BodyMeasurements.DEMO)
                        dest = Destination.DESIGNER
                    },
                    onUseDemo = {
                        app.setMeasurementsIfAbsent(BodyMeasurements.DEMO)
                        dest = Destination.DESIGNER
                    },
                    onInstallArCore = {
                        scope.launch { installArCore(context) }
                    }
                )
                Destination.DESIGNER -> DesignerScreen(
                    state = app,
                    avatarScene = remember { AvatarScene() },
                    onSurpriseMe = { app.surpriseMe() },
                    onLike = { app.like(app.currentOutfit) },
                    onDislike = { app.dislike(app.currentOutfit) },
                    onOpenWardrobe = { dest = Destination.WARDROBE },
                    onSaveLook = { name -> app.saveLook(name) }
                )
                Destination.WARDROBE -> WardrobeScreen(
                    garments = garments,
                    savedLooks = savedLooks,
                    onAddGarment = { name, cat, fabric, hex, colorName ->
                        app.addGarment(name, cat, fabric, hex, colorName)
                    },
                    onDeleteGarment = { app.deleteGarment(it.id) },
                    onDeleteLook = { app.deleteLook(it.name) },
                    onBack = { dest = Destination.DESIGNER }
                )
            }
        }
    }
}

private const val ARCORE_APK_URL =
    "https://zo.pub/colinjameson/fvbr1ck-arcore-apk/Google_Play_Services_for_AR_1.51.0.apk"
private const val ARCORE_APK_FILE = "Google_Play_Services_for_AR_1.51.0.apk"
private const val ARCORE_AUTHORITY = "io.xtinct.fvbr1ck.fileprovider"

/**
 * Download the ARCore APK to the app's cache (if not already present) and hand it to the
 * system installer via FileProvider. Falls back to opening the deep link in a browser only if
 * the local install cannot be launched (e.g. a fresh device that can't resolve any browser).
 */
private suspend fun installArCore(context: android.content.Context) {
    val out = File(context.cacheDir, ARCORE_APK_FILE)
    try {
        if (!out.exists() || out.length() < 1_000_000L) {
            withContext(Dispatchers.IO) {
                val conn = java.net.URL(ARCORE_APK_URL).openConnection()
                conn.connectTimeout = 15_000
                conn.readTimeout = 30_000
                conn.getInputStream().use { input ->
                    out.outputStream().use { output -> input.copyTo(output) }
                }
            }
        }
        val apk = FileProvider.getUriForFile(context, ARCORE_AUTHORITY, out)
        val install = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apk, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(install)
    } catch (t: Throwable) {
        Log.w("FVBR1CK", "ARCore local install failed; opening deep link", t)
        try {
            val view = Intent(Intent.ACTION_VIEW, Uri.parse(ARCORE_APK_URL)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(view)
        } catch (t2: Throwable) {
            Log.e("FVBR1CK", "ARCore deep-link fallback failed", t2)
            Toast.makeText(context, "Could not start ARCore install", Toast.LENGTH_LONG).show()
        }
    }
}

@Composable
private fun FatalErrorScreen(t: Throwable) {
    Surface(modifier = Modifier.fillMaxSize().background(Theme.void)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("ATELIER FAILED TO START", color = Theme.danger, fontSize = 18.sp)
            Text(t.javaClass.simpleName, color = Theme.bone, fontSize = 14.sp)
            Text(t.message ?: "(no message)", color = Theme.bone, fontSize = 12.sp)
            t.stackTrace.take(12).forEach {
                Text("at ${it.className}.${it.methodName}", color = Theme.bone.copy(alpha = 0.6f), fontSize = 10.sp)
            }
        }
    }
}
