package com.feng.ios27launcher.home

import android.content.Context
import android.graphics.Canvas
import android.graphics.Outline
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.view.View
import android.view.ViewOutlineProvider

/** Ikon asli aplikasi dengan sudut membulat seragam ala iOS. */
class IconView(context: Context, private val icon: Drawable) : View(context) {
    init {
        outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                outline.setRoundRect(0, 0, view.width, view.height, view.width * 0.225f)
            }
        }
        clipToOutline = true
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
