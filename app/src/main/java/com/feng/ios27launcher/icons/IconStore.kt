package com.feng.ios27launcher.icons

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import com.feng.ios27launcher.core.AppInfo
import java.io.File

/** Nama, ikon pilihan, dan gaya ikon, disimpan lokal. */
class IconStore(private val context: Context) {
    private val prefs = context.getSharedPreferences("icons", Context.MODE_PRIVATE)
    var style: Int
        get() = prefs.getInt("style", 0)
        set(v) { prefs.edit().putInt("style", v).apply() }

    var packName: String?
        get() = prefs.getString("pack", null)
        set(v) { prefs.edit().putString("pack", v).apply() }
    private var cached: Pair<String, IconPack?>? = null

    @Synchronized
    private fun pack(): IconPack? {
        val name = packName ?: return null
        if (cached?.first != name) cached = name to runCatching { IconPack(context, name) }.getOrNull()
        return cached?.second
    }

    private fun file(key: String) = File(context.filesDir, "icon_" + key.replace('/', '_') + ".png")

    fun apply(app: AppInfo): AppInfo {
        val key = app.component.flattenToString()
        val custom = file(key)
        val icon = if (custom.exists()) Drawable.createFromPath(custom.path) ?: app.icon else runCatching { pack()?.icon(key) }.getOrNull() ?: app.icon
        return app.copy(label = prefs.getString(key, null) ?: app.label, icon = icon)
    }

    fun rename(key: String, name: String) = prefs.edit().putString(key, name).apply()

    fun setIcon(key: String, uri: Uri) {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val options = BitmapFactory.Options().apply {
            inSampleSize = maxOf(1, minOf(bounds.outWidth, bounds.outHeight) / 192)
        }
        val full = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            ?: error("gambar tidak terbaca")
        val side = minOf(full.width, full.height)
        val square = Bitmap.createBitmap(full, (full.width - side) / 2, (full.height - side) / 2, side, side)
        val bitmap = Bitmap.createScaledBitmap(square, 192, 192, true)
        file(key).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    fun reset(key: String) {
        prefs.edit().remove(key).apply()
        file(key).delete()
    }
}
