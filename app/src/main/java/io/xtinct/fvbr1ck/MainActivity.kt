package io.xtinct.fvbr1ck

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.xtinct.fvbr1ck.designsystem.Theme
import io.xtinct.fvbr1ck.designer.AvatarScene
import io.xtinct.fvbr1ck.designer.DesignerScreen
import io.xtinct.fvbr1ck.models.BodyMeasurements
import io.xtinct.fvbr1ck.scan.BodyScanCoordinator
import io.xtinct.fvbr1ck.scan.ScanIntroScreen
import io.xtinct.fvbr1ck.wardrobe.WardrobeScreen

class MainActivity : ComponentActivity() {
    private val scanCoordinator by lazy { BodyScanCoordinator(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { App(scanCoordinator) }
    }
}

private enum class Destination { INTRO, DESIGNER, WARDROBE }

@Composable
private fun App(scanCoordinator: BodyScanCoordinator) {
    val scope = rememberCoroutineScope()
    val app = remember { AppState(Fvbr1ckApplication.instance.wardrobe, scope) }
    var dest by remember {
        mutableStateOf(
            if (app.measurements == null) Destination.INTRO else Destination.DESIGNER
        )
    }
    val garments by app.wardrobe.garments.collectAsState()
    val savedLooks by app.wardrobe.savedLooks.collectAsState()
    val caps by scanCoordinator.capabilities.collectAsState()

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize().background(Theme.void)) {
            when (dest) {
                Destination.INTRO -> ScanIntroScreen(
                    capabilities = caps,
                    onBeginScan = { dest = Destination.DESIGNER },
                    onUseDemo = {
                        app.setMeasurementsIfAbsent(BodyMeasurements.DEMO)
                        dest = Destination.DESIGNER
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
