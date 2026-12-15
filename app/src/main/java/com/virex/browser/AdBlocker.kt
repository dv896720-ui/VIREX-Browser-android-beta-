package com.virex.browser

/** Chặn quảng cáo cơ bản theo tên miền (dùng trong shouldInterceptRequest). */
object AdBlocker {
    private val domains = hashSetOf(
        "doubleclick.net", "googlesyndication.com", "googleadservices.com", "adservice.google.com",
        "2mdn.net", "adnxs.com", "adsrvr.org", "advertising.com", "amazon-adsystem.com",
        "criteo.com", "criteo.net", "moatads.com", "openx.net", "outbrain.com", "pubmatic.com",
        "rubiconproject.com", "scorecardresearch.com", "taboola.com", "mgid.com", "popads.net",
        "propellerads.com", "exoclick.com", "adform.net", "smartadserver.com", "casalemedia.com",
        "admicro.vn", "adtima.vn", "eclick.vn"
    )

    /** Khớp tên miền và mọi tên miền con của nó. */
    fun isAd(host: String?): Boolean {
        var h = host?.lowercase() ?: return false
        while (true) {
            if (h in domains) return true
            val dot = h.indexOf('.')
            if (dot < 0) return false
            h = h.substring(dot + 1)
        }
    }
}
