package io.xtinct.fvbr1ck

import android.app.Application
import io.xtinct.fvbr1ck.wardrobe.WardrobeStore

class Fvbr1ckApplication : Application() {
    lateinit var wardrobe: WardrobeStore
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        wardrobe = WardrobeStore.build(this)
    }

    companion object {
        lateinit var instance: Fvbr1ckApplication
            private set
    }
}
