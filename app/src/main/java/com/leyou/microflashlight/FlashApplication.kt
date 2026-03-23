package com.leyou.microflashlight

import android.app.Application
import com.leyou.microflashlight.ads.AdManager
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class FlashApplication : Application(){
    override fun onCreate() {
        super.onCreate()
        AdManager.init(this)
    }
}
