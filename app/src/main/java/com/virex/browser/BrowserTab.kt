package com.virex.browser

import android.graphics.Bitmap
import android.webkit.WebView
import java.util.UUID

data class BrowserTab(
    val id: String = UUID.randomUUID().toString(),
    var url: String = "",
    var title: String = "Trang bắt đầu",
    var isStart: Boolean = true,
    var thumb: Bitmap? = null,
    var webView: WebView? = null
)
