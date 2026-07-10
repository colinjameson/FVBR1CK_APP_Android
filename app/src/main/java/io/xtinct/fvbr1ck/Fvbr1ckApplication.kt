package io.xtinct.fvbr1ck

import android.app.Application
import android.util.Log
import io.xtinct.fvbr1ck.wardrobe.InMemoryWardrobeFallback
import io.xtinct.fvbr1ck.wardrobe.WardrobeStoreShim
import io.xtinct.fvbr1ck.wardrobe.WardrobeStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class Fvbr1ckApplication : Application() {
    lateinit var wardrobe: WardrobeStoreShim
        private set

    val appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        instance = this
        try {
            wardrobe = WardrobeStore.build(this)
            // Seed the Room DB with Catalog.default on first launch (idempotent).
            appScope.launch {
                try {
                    wardrobe.load()
                } catch (t: Throwable) {
                    Log.e("FVBR1CK", "Wardrobe seed failed", t)
                }
            }
        } catch (t: Throwable) {
            Log.e("FVBR1CK", "Wardrobe init failed", t)
            // Don't crash the process — provide an in-memory fallback.
            wardrobe = InMemoryWardrobeFallback()
        }
    }

    companion object {
        lateinit var instance: Fvbr1ckApplication
            private set
    }
}
