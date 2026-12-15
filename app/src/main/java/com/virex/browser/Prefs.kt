package com.virex.browser

import android.content.Context
import android.content.SharedPreferences
import androidx.appcompat.app.AppCompatDelegate

/** Toàn bộ cài đặt của VIREX, lưu bằng SharedPreferences. */
class Prefs(context: Context) {
    val sp: SharedPreferences =
        context.applicationContext.getSharedPreferences("virex", Context.MODE_PRIVATE)

    var barBottom: Boolean
        get() = sp.getBoolean("bar_bottom", true)
        set(v) { sp.edit().putBoolean("bar_bottom", v).apply() }

    var theme: Int
        get() = sp.getInt("theme", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        set(v) { sp.edit().putInt("theme", v).apply() }

    var accentIndex: Int
        get() = sp.getInt("accent", 0)
        set(v) { sp.edit().putInt("accent", v).apply() }

    var startBgIndex: Int
        get() = sp.getInt("start_bg", 0)
        set(v) { sp.edit().putInt("start_bg", v).apply() }

    var engineIndex: Int
        get() = sp.getInt("engine", 0)
        set(v) { sp.edit().putInt("engine", v).apply() }

    var adBlock: Boolean
        get() = sp.getBoolean("adblock", false)
        set(v) { sp.edit().putBoolean("adblock", v).apply() }

    var desktop: Boolean
        get() = sp.getBoolean("desktop", false)
        set(v) { sp.edit().putBoolean("desktop", v).apply() }

    /** Đặt true sau khi xóa dữ liệu để MainActivity xóa lịch sử của các tab đang mở. */
    var historyCleared: Boolean
        get() = sp.getBoolean("history_cleared", false)
        set(v) { sp.edit().putBoolean("history_cleared", v).apply() }

    val accent: Int get() = ACCENTS[accentIndex.coerceIn(0, ACCENTS.lastIndex)].second
    val searchBase: String get() = ENGINES[engineIndex.coerceIn(0, ENGINES.lastIndex)].second

    companion object {
        val ACCENTS = listOf(
            "Cyan" to 0xFF22D3EE.toInt(),
            "Xanh lam" to 0xFF3B82F6.toInt(),
            "Tím" to 0xFF8B5CF6.toInt(),
            "Xanh lá" to 0xFF22C55E.toInt(),
            "Cam" to 0xFFF97316.toInt()
        )

        /** (tên, màu đầu, màu cuối). Màu đầu = 0 nghĩa là dùng nền mặc định theo giao diện. */
        val START_BGS = listOf(
            Triple("Mặc định", 0, 0),
            Triple("Aurora", 0xFF0B0F19.toInt(), 0xFF1E293B.toInt()),
            Triple("Tím đêm", 0xFF1E1B4B.toInt(), 0xFF5B21B6.toInt()),
            Triple("Đại dương", 0xFF082F49.toInt(), 0xFF0E7490.toInt()),
            Triple("Hoàng hôn", 0xFF3B0764.toInt(), 0xFFC2410C.toInt())
        )

        val ENGINES = listOf(
            "Google" to "https://www.google.com/search?q=",
            "DuckDuckGo" to "https://duckduckgo.com/?q=",
            "Bing" to "https://www.bing.com/search?q=",
            "Cốc Cốc" to "https://coccoc.com/search?query="
        )
    }
}
