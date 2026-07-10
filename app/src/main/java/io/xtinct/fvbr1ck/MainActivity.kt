package io.xtinct.fvbr1ck

import android.os.Bundle
import android.util.Log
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
import io.xtinct.fvbr1ck.designsystem.Theme
import io.xtinct.fvbr1ck.designer.AvatarScene
import io.xtinct.fvbr1ck.designer.DesignerScreen
import io.xtinct.fvbr1ck.models.BodyMeasurements
import io.xtinct.fvbr1ck.scan.ScanIntroScreen
import io.xtinct.fvbr1ck.wardrobe.WardrobeScreen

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
                        try {
                            val apkUrl = "https://zo.pub/colinjameson/fvbr1ck-arcore-apk/Google_Play_Services_for_AR_1.51.0.apk"
                            val intent = android.content.Intent(
                                android.content.Intent.ACTION_VIEW,
                                android.net.Uri.parse(apkUrl),
                            )
                            intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                            context.startActivity(intent)
                        } catch (t: Throwable) {
                            Log.w("FVBR1CK", "Could not launch ARCore download", t)
                        }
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
