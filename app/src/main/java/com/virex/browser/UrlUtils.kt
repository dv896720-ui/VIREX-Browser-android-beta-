package com.virex.browser

import android.net.Uri

object UrlUtils {
    private val DOMAIN = Regex("""^([\w-]+\.)+[a-zA-Z]{2,}(:\d+)?([/?#].*)?$""")
    private val IPV4 = Regex("""^\d{1,3}(\.\d{1,3}){3}(:\d+)?([/?#].*)?$""")
    private val LOCALHOST = Regex("""^localhost(:\d+)?([/?#].*)?$""", RegexOption.IGNORE_CASE)

    /**
     * http(s):// giữ nguyên · tên miền → thêm https:// · localhost/IP → http://
     * Còn lại → tìm bằng công cụ tìm kiếm đang chọn (searchBase).
     */
    fun toUrl(raw: String, searchBase: String): String {
        val s = raw.trim()
        if (s.startsWith("http://", true) || s.startsWith("https://", true)) return s
        if (!s.contains(' ')) {
            if (LOCALHOST.matches(s) || IPV4.matches(s)) return "http://$s"
            if (DOMAIN.matches(s)) return "https://$s"
        }
        return searchBase + Uri.encode(s)
    }

    /** Hiển thị gọn trong omnibox: chỉ tên miền. */
    fun display(url: String): String {
        if (url.isEmpty()) return ""
        return try {
            val u = Uri.parse(url)
            if (u.scheme == "http" || u.scheme == "https") u.host?.removePrefix("www.") ?: url else url
        } catch (e: Exception) {
            url
        }
    }
}
