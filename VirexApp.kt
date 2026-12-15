package com.virex.browser

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate

class VirexApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Áp dụng lựa chọn Sáng/Tối của người dùng (mặc định: theo hệ thống) trước khi mở Activity
        val mode = getSharedPreferences("virex", MODE_PRIVATE)
            .getInt("theme", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        AppCompatDelegate.setDefaultNightMode(mode)
    }
}
