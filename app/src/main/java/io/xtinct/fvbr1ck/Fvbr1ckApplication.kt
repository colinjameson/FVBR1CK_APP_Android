package io.xtinct.fvbr1ck

import android.app.Application
import io.xtinct.fvbr1ck.wardrobe.WardrobeStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class Fvbr1ckApplication : Application() {
    lateinit var wardrobe: WardrobeStore
        private set

    val appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        instance = this
        wardrobe = WardrobeStore.build(this)
        // Seed the Room DB with Catalog.default on first launch (idempotent).
        appScope.launch { wardrobe.load() }
    }

    companion object {
        lateinit var instance: Fvbr1ckApplication
            private set
    }
}
