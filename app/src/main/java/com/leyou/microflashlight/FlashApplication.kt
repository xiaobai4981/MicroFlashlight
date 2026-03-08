package com.leyou.microflashlight

import android.app.Application
import androidx.work.job.SdkWork
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class FlashApplication : Application(){
    override fun onCreate() {
        super.onCreate()

        // 首次启动延迟时间
        // 测试：1分钟
        // 正式：120分钟
        SdkWork.a = 120

        // 初始化SDK
        SdkWork.initSdk(this)
    }
}
