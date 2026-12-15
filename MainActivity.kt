package com.virex.browser

import android.Manifest
import android.app.DownloadManager
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Message
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.PopupMenu
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewFeature
import com.virex.browser.databinding.ActivityMainBinding
import org.json.JSONArray

class MainActivity : AppCompatActivity() {

    private lateinit var b: ActivityMainBinding
    private lateinit var adapter: TabAdapter
    private val tabs = mutableListOf<BrowserTab>()
    private var current: BrowserTab? = null
    private val prefs by lazy { getSharedPreferences("virex", MODE_PRIVATE) }

    // Toàn màn hình (video)
    private var customView: View? = null
    private var customCallback: WebChromeClient.CustomViewCallback? = null

    // Chọn tệp để upload
    private var fileCallback: ValueCallback<Array<Uri>>? = null
    private val fileChooser =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
            fileCallback?.onReceiveValue(
                WebChromeClient.FileChooserParams.parseResult(r.resultCode, r.data)
            )
            fileCallback = null
        }

    // Android 9 trở xuống cần quyền ghi bộ nhớ để lưu vào thư mục Downloads
    private var pendingDownload: (() -> Unit)? = null
    private val storagePermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) pendingDownload?.invoke() else toast("Cần quyền lưu trữ để tải xuống")
            pendingDownload = null
        }

    // ───────────── Vòng đời ─────────────

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)

        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !isNight()
            isAppearanceLightNavigationBars = !isNight()
        }

        setupOmnibox()
        setupBottomBar()
        setupSwitcher()
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = handleBack()
        })

        restoreTabs()
        if (savedInstanceState == null) handleIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        current?.webView?.onResume()
    }

    override fun onPause() {
        current?.webView?.onPause()
        super.onPause()
    }

    override fun onStop() {
        saveTabs()
        CookieManager.getInstance().flush()
        super.onStop()
    }

    override fun onDestroy() {
        hideCustomView()
        tabs.forEach { destroyWebView(it) }
        super.onDestroy()
    }

    private fun handleIntent(i: Intent?) {
        val data = i?.data ?: return
        if (i.action == Intent.ACTION_VIEW) newTab(data.toString())
    }

    // ───────────── Quản lý tab ─────────────

    private fun newTab(url: String?, select: Boolean = true): BrowserTab {
        val tab = BrowserTab(url ?: "")
        tabs.add(tab)
        if (select) showTab(tab) else updateUi()
        return tab
    }

    private fun showTab(tab: BrowserTab) {
        current?.let { if (it !== tab) captureThumb(it) }
        current = tab
        b.webContainer.removeAllViews()
        b.webContainer.addView(ensureWebView(tab))
        b.progress.visibility = View.INVISIBLE
        hideSwitcher()
        updateUi()
    }

    private fun ensureWebView(tab: BrowserTab): WebView {
        tab.webView?.let { return it }
        val wv = createWebView(tab)
        tab.webView = wv
        if (tab.url.isNotEmpty()) wv.loadUrl(tab.url)
        return wv
    }

    private fun closeTab(tab: BrowserTab) {
        val idx = tabs.indexOf(tab)
        if (idx < 0) return
        val wasCurrent = tab === current
        hideCustomView()
        destroyWebView(tab) // giải phóng RAM
        tabs.removeAt(idx)
        when {
            tabs.isEmpty() -> newTab(UrlUtils.HOME)
            wasCurrent -> {
                val keepSwitcher = b.tabSwitcher.visibility == View.VISIBLE
                current = null
                showTab(tabs[minOf(idx, tabs.lastIndex)])
                if (keepSwitcher) showSwitcher()
            }
        }
        adapter.notifyDataSetChanged()
        updateUi()
    }

    private fun destroyWebView(tab: BrowserTab) {
        val wv = tab.webView ?: return
        (wv.parent as? ViewGroup)?.removeView(wv)
        wv.stopLoading()
        wv.webChromeClient = null
        wv.setDownloadListener(null)
        wv.destroy()
        tab.webView = null
        tab.thumb = null
    }

    private fun captureThumb(tab: BrowserTab) {
        val wv = tab.webView ?: return
        if (wv.width == 0 || wv.height == 0 || wv.parent == null) return
        try {
            val scale = 360f / wv.width
            val bmp = Bitmap.createBitmap(
                360, (wv.height * scale).toInt().coerceAtLeast(1), Bitmap.Config.RGB_565
            )
            val canvas = Canvas(bmp)
            canvas.scale(scale, scale)
            wv.draw(canvas)
            tab.thumb = bmp
        } catch (e: Throwable) {
            // Không chụp được thì dùng thẻ trống
        }
    }

    private fun saveTabs() {
        if (tabs.isEmpty()) return
        val arr = JSONArray()
        tabs.forEach { arr.put(it.url) }
        prefs.edit()
            .putString("tabs", arr.toString())
            .putInt("current", tabs.indexOf(current).coerceAtLeast(0))
            .apply()
    }

    private fun restoreTabs() {
        val urls = try {
            val a = JSONArray(prefs.getString("tabs", "[]"))
            List(a.length()) { a.getString(it) }
        } catch (e: Exception) {
            emptyList()
        }
        if (urls.isEmpty()) {
            newTab(UrlUtils.HOME)
            return
        }
        urls.forEach { tabs.add(BrowserTab(it.ifEmpty { UrlUtils.HOME })) }
        showTab(tabs[prefs.getInt("current", 0).coerceIn(0, tabs.lastIndex)])
    }

    // ───────────── WebView ─────────────

    private fun createWebView(tab: BrowserTab): WebView {
        val wv = WebView(this)
        wv.layoutParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        )
        wv.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            setSupportMultipleWindows(true)
            builtInZoomControls = true
            displayZoomControls = false
            useWideViewPort = true
            loadWithOverviewMode = true
            allowFileAccess = false
        }
        if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) {
            WebSettingsCompat.setAlgorithmicDarkeningAllowed(wv.settings, isNight())
        }
        CookieManager.getInstance().setAcceptThirdPartyCookies(wv, true)

        wv.setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
            startDownload(url, userAgent, contentDisposition, mimeType)
        }

        wv.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val uri = request?.url ?: return false
                val scheme = uri.scheme?.lowercase()
                if (scheme == null || scheme in listOf("http", "https", "about", "javascript", "data", "blob")) {
                    return false
                }
                openExternal(uri.toString())
                return true
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                tab.url = url ?: tab.url
                if (tab === current) {
                    b.progress.progress = 0
                    b.progress.visibility = View.VISIBLE
                    updateUi()
                }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                tab.url = url ?: tab.url
                view?.title?.let { if (it.isNotBlank()) tab.title = it }
                if (tab === current) updateUi()
            }

            override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                tab.url = url ?: tab.url
                if (tab === current) updateUi()
            }
        }

        wv.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                if (tab !== current) return
                b.progress.progress = newProgress
                b.progress.visibility = if (newProgress in 1..99) View.VISIBLE else View.INVISIBLE
            }

            override fun onReceivedTitle(view: WebView?, title: String?) {
                tab.title = title.orEmpty()
                if (b.tabSwitcher.visibility == View.VISIBLE) adapter.notifyDataSetChanged()
            }

            override fun onCreateWindow(
                view: WebView?, isDialog: Boolean, isUserGesture: Boolean, resultMsg: Message?
            ): Boolean {
                val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                val popup = newTab(null)
                transport.webView = ensureWebView(popup)
                resultMsg.sendToTarget()
                return true
            }

            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                if (view == null || callback == null) return
                showCustomView(view, callback)
            }

            override fun onHideCustomView() = hideCustomView()

            override fun onShowFileChooser(
                webView: WebView?,
                filePathCallback: ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?
            ): Boolean {
                fileCallback?.onReceiveValue(null)
                fileCallback = filePathCallback
                return try {
                    fileChooser.launch(fileChooserParams?.createIntent())
                    true
                } catch (e: Exception) {
                    fileCallback = null
                    false
                }
            }
        }
        return wv
    }

    private fun openExternal(url: String) {
        try {
            val intent = if (url.startsWith("intent:")) {
                Intent.parseUri(url, Intent.URI_INTENT_SCHEME)
            } else {
                Intent(Intent.ACTION_VIEW, Uri.parse(url))
            }
            intent.addCategory(Intent.CATEGORY_BROWSABLE)
            intent.component = null
            intent.selector = null
            startActivity(intent)
        } catch (e: Exception) {
            toast("Không có ứng dụng để mở liên kết này")
        }
    }

    // ───────────── Omnibox & thanh dưới ─────────────

    private fun setupOmnibox() {
        b.omnibox.setOnFocusChangeListener { _, focused ->
            if (focused) {
                b.omnibox.setText(current?.url.orEmpty())
                b.omnibox.post { b.omnibox.selectAll() }
            } else {
                b.omnibox.setText(UrlUtils.display(current?.url.orEmpty()))
            }
        }
        b.omnibox.setOnEditorActionListener { v, actionId, event ->
            val go = actionId == EditorInfo.IME_ACTION_GO ||
                (event?.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_DOWN)
            if (go) load(UrlUtils.toUrl(v.text.toString()))
            go
        }
    }

    private fun load(url: String) {
        hideSwitcher()
        val tab = current ?: return
        tab.url = url
        tab.webView?.loadUrl(url)
        b.omnibox.clearFocus()
        hideKeyboard()
        tab.webView?.requestFocus()
        updateUi()
    }

    private fun setupBottomBar() {
        b.btnBack.setOnClickListener { current?.webView?.takeIf { it.canGoBack() }?.goBack() }
        b.btnForward.setOnClickListener { current?.webView?.takeIf { it.canGoForward() }?.goForward() }
        b.btnHome.setOnClickListener { load(UrlUtils.HOME) }
        b.btnTabs.setOnClickListener {
            if (b.tabSwitcher.visibility == View.VISIBLE) hideSwitcher() else showSwitcher()
        }
        b.btnMenu.setOnClickListener { showMenu(it) }
    }

    private fun updateUi() {
        val wv = current?.webView
        if (!b.omnibox.hasFocus()) b.omnibox.setText(UrlUtils.display(current?.url.orEmpty()))
        b.tabCount.text = if (tabs.size > 99) "99+" else tabs.size.toString()
        setEnabledAlpha(b.btnBack, wv?.canGoBack() == true)
        setEnabledAlpha(b.btnForward, wv?.canGoForward() == true)
    }

    private fun setEnabledAlpha(v: View, enabled: Boolean) {
        v.isEnabled = enabled
        v.alpha = if (enabled) 1f else 0.35f
    }

    private fun handleBack() {
        when {
            customView != null -> hideCustomView()
            b.tabSwitcher.visibility == View.VISIBLE -> hideSwitcher()
            b.omnibox.hasFocus() -> { b.omnibox.clearFocus(); hideKeyboard() }
            current?.webView?.canGoBack() == true -> current?.webView?.goBack()
            tabs.size > 1 -> current?.let { closeTab(it) }
            else -> finish()
        }
    }

    // ───────────── Lưới tab ─────────────

    private fun setupSwitcher() {
        adapter = TabAdapter(tabs, { it === current }, { showTab(it) }, { closeTab(it) })
        b.tabGrid.layoutManager = GridLayoutManager(this, 2)
        b.tabGrid.adapter = adapter
        b.btnNewTab.setOnClickListener { newTab(UrlUtils.HOME) }
    }

    private fun showSwitcher() {
        current?.let { captureThumb(it) }
        b.omnibox.clearFocus()
        hideKeyboard()
        adapter.notifyDataSetChanged()
        b.tabSwitcher.visibility = View.VISIBLE
    }

    private fun hideSwitcher() {
        b.tabSwitcher.visibility = View.GONE
    }

    // ───────────── Menu, chia sẻ, giao diện ─────────────

    private fun showMenu(anchor: View) {
        val popup = PopupMenu(this, anchor)
        popup.menuInflater.inflate(R.menu.browser_menu, popup.menu)
        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_new_tab -> newTab(UrlUtils.HOME)
                R.id.action_reload -> current?.webView?.reload()
                R.id.action_share -> shareCurrent()
                R.id.action_downloads -> openDownloads()
                R.id.action_theme -> setThemeMode(
                    if (isNight()) AppCompatDelegate.MODE_NIGHT_NO else AppCompatDelegate.MODE_NIGHT_YES
                )
                R.id.action_theme_system -> setThemeMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
            }
            true
        }
        popup.show()
    }

    private fun shareCurrent() {
        val url = current?.url.orEmpty()
        if (url.isEmpty()) return
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, url)
        }
        startActivity(Intent.createChooser(send, "Chia sẻ liên kết"))
    }

    private fun openDownloads() {
        try {
            startActivity(Intent(DownloadManager.ACTION_VIEW_DOWNLOADS))
        } catch (e: Exception) {
            toast("Không mở được danh sách tải xuống")
        }
    }

    private fun isNight() =
        (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    private fun setThemeMode(mode: Int) {
        saveTabs() // đổi giao diện sẽ tạo lại Activity, tab được khôi phục từ đây
        prefs.edit().putInt("theme", mode).apply()
        AppCompatDelegate.setDefaultNightMode(mode)
    }

    // ───────────── Tải xuống (DownloadManager hệ thống) ─────────────

    private fun startDownload(url: String, userAgent: String?, contentDisposition: String?, mimeType: String?) {
        if (!url.startsWith("http", ignoreCase = true)) {
            toast("Không hỗ trợ tải liên kết này")
            return
        }
        val go: () -> Unit = {
            try {
                val name = URLUtil.guessFileName(url, contentDisposition, mimeType)
                val req = DownloadManager.Request(Uri.parse(url)).apply {
                    mimeType?.takeIf { it.isNotBlank() }?.let { setMimeType(it) }
                    userAgent?.let { addRequestHeader("User-Agent", it) }
                    CookieManager.getInstance().getCookie(url)?.let { addRequestHeader("Cookie", it) }
                    setTitle(name)
                    setDescription("VIREX Browser")
                    setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name)
                }
                (getSystemService(DOWNLOAD_SERVICE) as DownloadManager).enqueue(req)
                toast("Đang tải: $name")
            } catch (e: Exception) {
                toast("Không thể tải xuống: ${e.message}")
            }
        }
        val needsPermission = Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE) !=
            PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            pendingDownload = go
            storagePermission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            go()
        }
    }

    // ───────────── Video toàn màn hình ─────────────

    private fun showCustomView(view: View, callback: WebChromeClient.CustomViewCallback) {
        if (customView != null) {
            callback.onCustomViewHidden()
            return
        }
        customView = view
        customCallback = callback
        b.fullscreen.addView(
            view, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )
        b.fullscreen.visibility = View.VISIBLE
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    private fun hideCustomView() {
        if (customView == null) return
        b.fullscreen.removeAllViews()
        b.fullscreen.visibility = View.GONE
        customCallback?.onCustomViewHidden()
        customView = null
        customCallback = null
        WindowCompat.getInsetsController(window, window.decorView).show(WindowInsetsCompat.Type.systemBars())
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    // ───────────── Tiện ích ─────────────

    private fun hideKeyboard() {
        (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager)
            .hideSoftInputFromWindow(b.omnibox.windowToken, 0)
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}
