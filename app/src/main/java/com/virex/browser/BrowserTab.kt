package com.virex.browser

import android.graphics.Bitmap
import android.webkit.WebView

/** Một tab. WebView được tạo lười (lazy) khi tab được mở lần đầu và destroy() khi đóng. */
class BrowserTab(var url: String = "") {
    var title: String = "Tab mới"
    var webView: WebView? = null
    var thumb: Bitmap? = null
}
