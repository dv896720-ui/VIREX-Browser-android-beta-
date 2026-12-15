package com.virex.browser

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate

class VirexApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Áp dụng lựa chọn Sáng/Tối (mặc định: theo hệ thống) trước khi mở Activity
        AppCompatDelegate.setDefaultNightMode(Prefs(this).theme)
    }
}
