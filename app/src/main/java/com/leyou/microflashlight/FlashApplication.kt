package com.leyou.microflashlight

import android.app.Application
import com.leyou.microflashlight.ads.AdManager
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

@HiltAndroidApp
class FlashApplication : Application(){
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    override fun onCreate() {
        super.onCreate()
        AdManager.init(this)

        appScope.launch {
            val enabled = fetchRemoteConfig()

            withContext(Dispatchers.Main) {
                AdManager.setEnabled(enabled)
            }
        }
    }

    private suspend fun fetchRemoteConfig(): Boolean {
        return try {
            val url = URL("https://lyhd-7e893.web.app/appText/chenggongyingjia888@gmail.com/MicroFlashlight.txt")
            val conn = url.openConnection() as HttpURLConnection
            conn.connectTimeout = 3000
            conn.readTimeout = 3000

            val text = conn.inputStream.bufferedReader().readText().trim()
            val map = text.split("=")
                .map { it.trim() }

            if (map.size == 2 && map[0] == "enableAd") {
                map[1].toBoolean()
            } else {
                false
            }
        } catch (e: Exception) {
            false // 默认关闭
        }
    }
}
