package com.virex.browser

import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.appcompat.widget.SwitchCompat
import androidx.core.view.WindowCompat
import com.virex.browser.databinding.ActivitySettingsBinding

class SettingsActivity : AppCompatActivity() {

    private lateinit var b: ActivitySettingsBinding
    private lateinit var prefs: Prefs

    private val themeModes = listOf(
        AppCompatDelegate.MODE_NIGHT_NO,
        AppCompatDelegate.MODE_NIGHT_YES,
        AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        b = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(b.root)

        val night = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !night
            isAppearanceLightNavigationBars = !night
        }

        b.btnBack.setOnClickListener { finish() }
        build()
    }

    private fun build() {
        b.list.removeAllViews()

        var card = section("Giao diện")
        choiceRow(card, "Vị trí thanh địa chỉ", if (prefs.barBottom) "Dưới đáy (Safari)" else "Trên cùng") {
            pick("Vị trí thanh địa chỉ", listOf("Dưới đáy (Safari)", "Trên cùng"), if (prefs.barBottom) 0 else 1) {
                prefs.barBottom = it == 0
            }
        }
        choiceRow(card, "Giao diện", listOf("Sáng", "Tối", "Theo hệ thống")[themeModes.indexOf(prefs.theme).coerceAtLeast(2)]) {
            pick("Giao diện", listOf("Sáng", "Tối", "Theo hệ thống"), themeModes.indexOf(prefs.theme).coerceAtLeast(0)) {
                prefs.theme = themeModes[it]
                AppCompatDelegate.setDefaultNightMode(themeModes[it])
            }
        }
        val accentName = Prefs.ACCENTS[prefs.accentIndex.coerceIn(0, Prefs.ACCENTS.lastIndex)].first
        val accentText = SpannableString("● $accentName").apply {
            setSpan(ForegroundColorSpan(prefs.accent), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        choiceRow(card, "Màu chủ đạo", accentText) {
            pick("Màu chủ đạo", Prefs.ACCENTS.map { it.first }, prefs.accentIndex) { prefs.accentIndex = it }
        }
        choiceRow(card, "Nền Start Page", Prefs.START_BGS[prefs.startBgIndex.coerceIn(0, Prefs.START_BGS.lastIndex)].first) {
            pick("Nền Start Page", Prefs.START_BGS.map { it.first }, prefs.startBgIndex) { prefs.startBgIndex = it }
        }

        card = section("Tìm kiếm")
        choiceRow(card, "Công cụ tìm kiếm mặc định", Prefs.ENGINES[prefs.engineIndex.coerceIn(0, Prefs.ENGINES.lastIndex)].first) {
            pick("Công cụ tìm kiếm", Prefs.ENGINES.map { it.first }, prefs.engineIndex) { prefs.engineIndex = it }
        }

        card = section("Duyệt web")
        switchRow(card, "Chặn quảng cáo cơ bản", "Lọc các tên miền quảng cáo phổ biến", prefs.adBlock) { prefs.adBlock = it }
        switchRow(card, "Chế độ máy tính", "Yêu cầu phiên bản trang web dành cho máy tính", prefs.desktop) { prefs.desktop = it }

        card = section("Quyền riêng tư")
        row(card, "Xóa toàn bộ dữ liệu duyệt web", "Bộ nhớ đệm, cookie và lịch sử", null, danger = true) {
            AlertDialog.Builder(this)
                .setTitle("Xóa dữ liệu duyệt web?")
                .setMessage("Cache, cookie và lịch sử sẽ bị xóa. Bạn sẽ bị đăng xuất khỏi các trang web.")
                .setPositiveButton("Xóa") { _, _ -> clearBrowsingData() }
                .setNegativeButton("Hủy", null)
                .show()
        }

        val version = try {
            packageManager.getPackageInfo(packageName, 0).versionName
        } catch (e: Exception) {
            ""
        }
        b.list.addView(TextView(this).apply {
            text = "VIREX Browser $version"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(getColor(R.color.virex_muted))
            setPadding(0, dp(24), 0, dp(8))
        })
    }

    private fun clearBrowsingData() {
        CookieManager.getInstance().apply { removeAllCookies(null); flush() }
        WebStorage.getInstance().deleteAllData()
        WebView(this).apply { clearCache(true); destroy() }
        prefs.historyCleared = true // MainActivity sẽ xóa lịch sử các tab đang mở khi quay lại
        Toast.makeText(this, "Đã xóa dữ liệu duyệt web", Toast.LENGTH_SHORT).show()
    }

    // ───────────── Dựng giao diện ─────────────

    private fun pick(title: String, items: List<String>, checked: Int, onPick: (Int) -> Unit) {
        AlertDialog.Builder(this)
            .setTitle(title)
            .setSingleChoiceItems(items.toTypedArray(), checked) { d, which ->
                onPick(which)
                d.dismiss()
                build()
            }
            .setNegativeButton("Hủy", null)
            .show()
    }

    private fun section(title: String): LinearLayout {
        b.list.addView(TextView(this).apply {
            text = title
            textSize = 13f
            setTextColor(getColor(R.color.virex_muted))
            setPadding(dp(8), dp(18), dp(8), dp(8))
        })
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_card)
        }
        b.list.addView(card, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        return card
    }

    private fun row(
        card: LinearLayout, title: String, subtitle: CharSequence?, trailing: View?,
        danger: Boolean = false, onClick: (() -> Unit)?
    ) {
        if (card.childCount > 0) {
            card.addView(View(this).apply { setBackgroundColor(getColor(R.color.virex_line)) },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1).apply { marginStart = dp(16) })
        }
        val r = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            if (onClick != null) {
                isClickable = true
                isFocusable = true
                val tv = android.util.TypedValue()
                theme.resolveAttribute(android.R.attr.selectableItemBackground, tv, true)
                foreground = getDrawable(tv.resourceId)
                setOnClickListener { onClick() }
            }
        }
        val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        texts.addView(TextView(this).apply {
            text = title
            textSize = 15f
            setTextColor(if (danger) 0xFFE5484D.toInt() else getColor(R.color.virex_text))
        })
        if (subtitle != null) {
            texts.addView(TextView(this).apply {
                text = subtitle
                textSize = 12f
                setTextColor(getColor(R.color.virex_muted))
            })
        }
        r.addView(texts, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        trailing?.let { r.addView(it) }
        card.addView(r, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
    }

    private fun choiceRow(card: LinearLayout, title: String, value: CharSequence, onClick: () -> Unit) {
        val v = TextView(this).apply {
            text = value
            textSize = 14f
            setTextColor(getColor(R.color.virex_muted))
        }
        row(card, title, null, v, onClick = onClick)
    }

    private fun switchRow(card: LinearLayout, title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
        val on = prefs.accent
        val sw = SwitchCompat(this).apply {
            isChecked = checked
            val states = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf())
            thumbTintList = ColorStateList(states, intArrayOf(on, getColor(R.color.virex_muted)))
            trackTintList = ColorStateList(
                states, intArrayOf(Color.argb(0x66, Color.red(on), Color.green(on), Color.blue(on)), getColor(R.color.virex_field))
            )
            setOnCheckedChangeListener { _, c -> onChange(c) }
        }
        row(card, title, subtitle, sw) { sw.toggle() }
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}
