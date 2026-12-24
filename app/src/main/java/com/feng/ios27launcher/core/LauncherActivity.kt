package com.feng.ios27launcher.core

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.*
import com.feng.ios27launcher.home.HomePager
import com.feng.ios27launcher.home.IconView
import kotlin.concurrent.thread

class LauncherActivity : Activity() {
    private lateinit var root: LinearLayout
    private lateinit var pager: HomePager
    private lateinit var dots: TextView
    private lateinit var dock: LinearLayout
    private var shown = ""

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; fitsSystemWindows = true }
        pager = HomePager(this)
        dots = TextView(this).apply { gravity = Gravity.CENTER; setTextColor(Color.WHITE) }
        dock = LinearLayout(this).apply {
            setPadding(dp(4), dp(14), dp(4), dp(14))
            background = GradientDrawable().apply {
                cornerRadius = dp(32).toFloat()
                setColor(0x40FFFFFF)
                setStroke(dp(1), 0x55FFFFFF)
            }
        }
        root.addView(pager, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(dots, -1, dp(28))
        root.addView(dock, LinearLayout.LayoutParams(-1, -2).apply { setMargins(dp(12), 0, dp(12), dp(12)) })
        setContentView(root)
        pager.onPage = { page ->
            dots.text = (0 until pager.pages.childCount).joinToString("  ") { if (it == page) "●" else "○" }
        }
    }

    override fun onResume() {
        super.onResume()
        thread {
            val apps = AppDiscovery.load(this)
            val pinned = AppDiscovery.dockApps(this, apps)
            val key = apps.joinToString { it.component.flattenToString() + it.label }
            runOnUiThread { pager.post { if (key != shown) { shown = key; render(apps, pinned) } } }
        }
    }

    private fun render(apps: List<AppInfo>, pinned: List<AppInfo>) {
        dock.removeAllViews()
        pinned.forEach { dock.addView(cell(it, false), LinearLayout.LayoutParams(0, -2, 1f)) }
        dock.visibility = if (pinned.isEmpty()) View.GONE else View.VISIBLE

        pager.pages.removeAllViews()
        val columns = maxOf(4, pager.width / dp(96))
        val rows = maxOf(1, pager.height / dp(100))
        (apps - pinned.toSet()).chunked(columns * rows).forEach { list ->
            val page = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            for (r in 0 until rows) {
                val row = LinearLayout(this)
                for (c in 0 until columns) {
                    val app = list.getOrNull(r * columns + c)
                    val view = if (app == null) View(this) else cell(app, true)
                    row.addView(view, LinearLayout.LayoutParams(0, -1, 1f))
                }
                page.addView(row, LinearLayout.LayoutParams(-1, 0, 1f))
            }
            pager.pages.addView(page, pager.width, pager.height)
        }
        pager.show(0)
    }

    private fun cell(app: AppInfo, label: Boolean) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        addView(IconView(context, app.icon), dp(60), dp(60))
        if (label) addView(TextView(context).apply {
            text = app.label
            textSize = 12f
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setShadowLayer(4f, 0f, 1f, 0x80000000.toInt())
        }, -1, -2)
        contentDescription = app.label
        setOnClickListener { launch(app) }
        setOnLongClickListener { details(app); true }
        setOnTouchListener { v, e ->
            v.alpha = if (e.actionMasked == MotionEvent.ACTION_DOWN) 0.6f else 1f
            false
        }
    }

    private fun launch(app: AppInfo) {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            .setComponent(app.component).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { startActivity(intent) }
            .onFailure { Toast.makeText(this, "Aplikasi tidak bisa dibuka", Toast.LENGTH_SHORT).show() }
    }

    private fun details(app: AppInfo) {
        val uri = Uri.fromParts("package", app.component.packageName, null)
        startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri))
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        pager.show(0)
    }

    @Deprecated("Launcher tidak ditutup dengan tombol kembali")
    override fun onBackPressed() {}
}
