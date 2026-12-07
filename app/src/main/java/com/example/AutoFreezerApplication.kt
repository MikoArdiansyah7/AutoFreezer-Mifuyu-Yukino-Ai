package com.example

import android.app.Application
import com.example.data.AutoFreezeStateHolder
import com.example.shizuku.ShizukuHelper

class AutoFreezerApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AutoFreezeStateHolder.init(this)
        ShizukuHelper.getInstance(this)
    }
}
