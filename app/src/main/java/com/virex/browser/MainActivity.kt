package com.virex.browser

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.view.GestureDetector
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.webkit.*
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.recyclerview.widget.GridLayoutManager
import com.virex.browser.databinding.ActivityMainBinding
import java.io.ByteArrayInputStream
import kotlin.math.abs

class MainActivity : AppCompatActivity() {

    private lateinit var b: ActivityMainBinding
    private lateinit var prefs: Prefs
    private val tabs = mutableListOf<BrowserTab>()
    private var currentIndex = 0
    private lateinit var tabAdapter: TabAdapter

    private val currentTab: BrowserTab get() = tabs[currentIndex]

    override fun onCreate(savedInstanceState: Bundle?) {
        prefs = Prefs(this)
        AppCompatDelegate.setDefaultNightMode(prefs.theme)
        super.onCreate(savedInstanceState)
        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)

        setupStartPage()
        setupOmniboxAndGestures()
        setupTabSwitcher()

        val initialUrl = intent?.dataString
        if (!initialUrl.isNullOrBlank()) openNewTab(initialUrl) else openNewTab(null)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (b.tabSwitcher.visibility == View.VISIBLE) {
                    b.tabSwitcher.visibility = View.GONE
                    return
                }
                val wv = currentTab.webView
                if (!currentTab.isStart && wv != null && wv.canGoBack()) {
                    wv.goBack()
                } else if (!currentTab.isStart) {
                    showStartPage(currentTab)
                } else {
                    finish()
                }
            }
        })
    }

    override fun onResume() {
        super.onResume()
        applyUserPreferences()
    }

    private fun applyUserPreferences() {
        val lp = b.safariBar.layoutParams as FrameLayout.LayoutParams
        lp.gravity = if (prefs.barBottom) Gravity.BOTTOM else Gravity.TOP
        b.safariBar.layoutParams = lp

        val bgTriple = Prefs.START_BGS[prefs.startBgIndex.coerceIn(0, Prefs.START_BGS.lastIndex)]
        if (bgTriple.second == 0) {
            b.startPage.setBackgroundColor(getColor(R.color.virex_bg))
            b.startTitle.setTextColor(getColor(R.color.virex_text))
            b.startSub.setTextColor(getColor(R.color.virex_muted))
        } else {
            b.startPage.background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(bgTriple.second, bgTriple.third)
            )
            b.startTitle.setTextColor(Color.WHITE)
            b.startSub.setTextColor(0xCCFFFFFF.toInt())
        }

        if (prefs.historyCleared) {
            prefs.historyCleared = false
            tabs.forEach { it.webView?.clearHistory() }
        }

        tabs.forEach { tab ->
            tab.webView?.settings?.userAgentString = if (prefs.desktop) {
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
            } else null
        }
        updateNavState()
    }

    private fun setupStartPage() {
        val favorites = listOf(
            "Google" to "https://google.com",
            "YouTube" to "https://youtube.com",
            "Facebook" to "https://facebook.com",
            "VnExpress" to "https://vnexpress.net",
            "GitHub" to "https://github.com",
            "Wikipedia" to "https://wikipedia.org",
            "TikTok" to "https://tiktok.com",
            "ChatGPT" to "https://chatgpt.com"
        )
        val d = resources.displayMetrics.density
        favorites.forEach { (name, url) ->
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding((6 * d).toInt(), (10 * d).toInt(), (6 * d).toInt(), (10 * d).toInt())
                setOnClickListener { loadUrlInCurrent(url) }
            }
            val icon = TextView(this).apply {
                text = name.take(1)
                textSize = 18f
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                background = GradientDrawable().apply {
                    cornerRadius = 16 * d
                    setColor(prefs.accent)
                }
            }
            val label = TextView(this).apply {
                text = name
                textSize = 11f
                setTextColor(getColor(R.color.virex_text))
                gravity = Gravity.CENTER
                maxLines = 1
                setPadding(0, (6 * d).toInt(), 0, 0)
            }
            item.addView(icon, LinearLayout.LayoutParams((48 * d).toInt(), (48 * d).toInt()))
            item.addView(label)
            val glp = android.widget.GridLayout.LayoutParams().apply {
                width = 0
                columnSpec = android.widget.GridLayout.spec(android.widget.GridLayout.UNDEFINED, 1f)
            }
            b.favoritesGrid.addView(item, glp)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupOmniboxAndGestures() {
        b.omnibox.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_GO || actionId == EditorInfo.IME_ACTION_SEARCH) {
                val input = b.omnibox.text.toString()
                if (input.isNotBlank()) {
                    loadUrlInCurrent(UrlUtils.toUrl(input, prefs.searchBase))
                    b.omnibox.clearFocus()
                    val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
                    imm.hideSoftInputFromWindow(b.omnibox.windowToken, 0)
                }
                true
            } else false
        }

        b.btnBack.setOnClickListener {
            if (!currentTab.isStart && currentTab.webView?.canGoBack() == true) {
                currentTab.webView?.goBack()
            } else if (!currentTab.isStart) {
                showStartPage(currentTab)
            }
        }
        b.btnForward.setOnClickListener {
            if (currentTab.isStart && currentTab.webView != null) {
                currentTab.isStart = false
                switchToTab(currentIndex)
            } else {
                currentTab.webView?.goForward()
            }
        }
        b.btnTabs.setOnClickListener {
            captureThumbnail(currentTab)
            tabAdapter.notifyDataSetChanged()
            b.tabSwitcher.visibility = View.VISIBLE
        }
        b.btnSettings.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        val detector = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onFling(e1: MotionEvent?, e2: MotionEvent, vx: Float, vy: Float): Boolean {
                if (e1 == null) return false
                val dx = e2.x - e1.x
                if (abs(dx) > 100 && abs(vx) > 200 && tabs.size > 1) {
                    val next = if (dx < 0) (currentIndex + 1) % tabs.size else (currentIndex - 1 + tabs.size) % tabs.size
                    switchToTab(next)
                    return true
                }
                return false
            }
        })
        b.safariBar.setOnTouchListener { _, event -> detector.onTouchEvent(event) }
    }

    private fun setupTabSwitcher() {
        tabAdapter = TabAdapter(
            tabs = tabs,
            isCurrent = { it == currentTab },
            accent = { prefs.accent },
            onSelect = { tab ->
                val idx = tabs.indexOf(tab)
                if (idx >= 0) switchToTab(idx)
                b.tabSwitcher.visibility = View.GONE
            },
            onClose = { tab -> closeTab(tab) }
        )
        b.tabsRecycler.layoutManager = GridLayoutManager(this, 2)
        b.tabsRecycler.adapter = tabAdapter

        b.btnNewTab.setOnClickListener {
            openNewTab(null)
            b.tabSwitcher.visibility = View.GONE
        }
        b.btnCloseSwitcher.setOnClickListener {
            b.tabSwitcher.visibility = View.GONE
        }
    }

    private fun openNewTab(url: String?) {
        val tab = BrowserTab(isStart = url.isNullOrBlank())
        tabs.add(tab)
        switchToTab(tabs.lastIndex)
        if (!url.isNullOrBlank()) loadUrlInCurrent(url)
    }

    private fun closeTab(tab: BrowserTab) {
        val idx = tabs.indexOf(tab)
        if (idx < 0) return
        tab.webView?.apply {
            stopLoading()
            destroy()
        }
        b.webContainer.removeView(tab.webView)
        tabs.removeAt(idx)
        if (tabs.isEmpty()) {
            openNewTab(null)
            b.tabSwitcher.visibility = View.GONE
        } else {
            currentIndex = idx.coerceAtMost(tabs.lastIndex)
            switchToTab(currentIndex)
            tabAdapter.notifyDataSetChanged()
        }
    }

    private fun switchToTab(index: Int) {
        currentIndex = index
        val tab = currentTab
        b.btnTabs.text = tabs.size.toString()
