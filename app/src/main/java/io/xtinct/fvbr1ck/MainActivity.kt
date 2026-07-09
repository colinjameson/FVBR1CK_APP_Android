package io.xtinct.fvbr1ck

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.xtinct.fvbr1ck.designsystem.Theme
import io.xtinct.fvbr1ck.designer.DesignerScreen
import io.xtinct.fvbr1ck.models.BodyMeasurements
import io.xtinct.fvbr1ck.scan.ScanIntroScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { App() }
    }
}

private enum class Destination { INTRO, DESIGNER }

@Composable
private fun App() {
    val app = remember { AppState(Fvbr1ckApplication.instance.wardrobe) }
    var dest by remember { mutableStateOf(Destination.INTRO) }

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize().background(Theme.void)) {
            when (dest) {
                Destination.INTRO -> ScanIntroScreen(
                    supportsDepth = true, // depth availability is detected inside the scan screen
                    onBeginScan = { dest = Destination.DESIGNER },
                    onUseDemo = {
                        app.setMeasurements(BodyMeasurements.demo)
                        dest = Destination.DESIGNER
                    }
                )
                Destination.DESIGNER -> DesignerScreen(
                    app = app,
                    onScan = { dest = Destination.INTRO }
                )
            }
        }
    }
}
