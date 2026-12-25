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
import com.feng.ios27launcher.icons.IconPack
import com.feng.ios27launcher.icons.IconStore
import android.app.AlertDialog
import kotlin.concurrent.thread

class LauncherActivity : Activity() {
    private lateinit var root: LinearLayout
    private lateinit var pager: HomePager
    private lateinit var dots: TextView
    private lateinit var dock: LinearLayout
    private var shown = ""
    private var picking: String? = null
    private val store by lazy { IconStore(this) }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        picking = state?.getString("picking")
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
        refresh()
    }

    private fun refresh() {
        thread {
            val found = AppDiscovery.load(this)
            val apps = found.map { store.apply(it) }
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
        addView(IconView(context, app.icon, store.style), dp(60), dp(60))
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
        setOnLongClickListener { menu(app); true }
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

    private fun changed() { shown = ""; refresh() }

    private fun menu(app: AppInfo) {
        val key = app.component.flattenToString()
        val items = arrayOf("Ubah nama", "Ganti ikon", "Kembalikan asli", "Gaya ikon", "Ganti wallpaper", "Icon pack", "Info aplikasi")
        AlertDialog.Builder(this).setTitle(app.label).setItems(items) { _, i ->
            when (i) {
                0 -> rename(app, key)
                1 -> {
                    picking = key
                    val pick = Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*")
                    startActivityForResult(pick, 1)
                }
                2 -> { store.reset(key); changed() }
                3 -> styles()
                4 -> startActivity(Intent.createChooser(Intent(Intent.ACTION_SET_WALLPAPER), "Wallpaper"))
                5 -> packs()
                else -> details(app)
            }
        }.show()
    }

    private fun rename(app: AppInfo, key: String) {
        val input = EditText(this).apply { setText(app.label); setSingleLine() }
        AlertDialog.Builder(this).setTitle("Ubah nama").setView(input)
            .setPositiveButton("Simpan") { _, _ ->
                val name = input.text.toString().trim()
                if (name.isNotEmpty()) { store.rename(key, name); changed() }
            }
            .setNegativeButton("Batal", null).show()
    }

    private fun packs() {
        val found = IconPack.installed(this)
        val names = listOf("Ikon asli") + found.map { it.second }
        val selected = found.indexOfFirst { it.first == store.packName } + 1
        AlertDialog.Builder(this).setTitle("Icon pack")
            .setSingleChoiceItems(names.toTypedArray(), selected) { dialog, i ->
                store.packName = if (i == 0) null else found[i - 1].first
                dialog.dismiss()
                changed()
            }.show()
    }

    private fun styles() {
        val names = arrayOf("Default", "Clear", "Tinted", "Dark")
        AlertDialog.Builder(this).setTitle("Gaya ikon")
            .setSingleChoiceItems(names, store.style) { dialog, i ->
                store.style = i
                dialog.dismiss()
                changed()
            }.show()
    }

    override fun onActivityResult(request: Int, result: Int, data: Intent?) {
        val key = picking
        val uri = data?.data
        if (request != 1 || result != RESULT_OK || key == null || uri == null) return
        runCatching { store.setIcon(key, uri) }
            .onSuccess { changed() }
            .onFailure { Toast.makeText(this, "Gambar gagal dibaca", Toast.LENGTH_SHORT).show() }
    }

    override fun onSaveInstanceState(out: Bundle) {
        super.onSaveInstanceState(out)
        out.putString("picking", picking)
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
