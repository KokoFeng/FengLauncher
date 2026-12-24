package com.feng.ios27launcher.home

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Outline
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.view.View
import android.view.ViewOutlineProvider

/** Ikon asli aplikasi dengan sudut membulat seragam ala iOS. */
class IconView(context: Context, private val icon: Drawable, style: Int = 0) : View(context) {
    init {
        outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                outline.setRoundRect(0, 0, view.width, view.height, view.width * 0.225f)
            }
        }
        clipToOutline = true
        if (style > 0) {
            val matrix = ColorMatrix().apply { setSaturation(0f) }
            // 1 = Clear (transparan), 2 = Tinted biru, 3 = Dark
            if (style == 2) matrix.postConcat(ColorMatrix().apply { setScale(0.55f, 0.75f, 1.2f, 1f) })
            if (style == 3) matrix.reset().also { matrix.setScale(0.6f, 0.6f, 0.6f, 1f) }
            val paint = Paint().apply {
                colorFilter = ColorMatrixColorFilter(matrix)
                if (style == 1) alpha = 170
            }
            setLayerType(LAYER_TYPE_HARDWARE, paint)
        }
    }

    override fun onDraw(canvas: Canvas) {
        if (icon is AdaptiveIconDrawable) {
            val extra = width / 4
            listOfNotNull(icon.background, icon.foreground).forEach {
                it.setBounds(-extra, -extra, width + extra, height + extra)
                it.draw(canvas)
            }
        } else {
            icon.setBounds(0, 0, width, height)
            icon.draw(canvas)
        }
    }
}
