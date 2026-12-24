package com.feng.ios27launcher.home

import android.content.Context
import android.view.MotionEvent
import android.widget.HorizontalScrollView
import android.widget.LinearLayout

class HomePager(context: Context) : HorizontalScrollView(context) {
    val pages = LinearLayout(context)
    var onPage: (Int) -> Unit = {}
    private var start = 0

    init {
        isHorizontalScrollBarEnabled = false
        overScrollMode = OVER_SCROLL_NEVER
        addView(pages)
    }

    override fun onInterceptTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked == MotionEvent.ACTION_DOWN && width > 0) start = (scrollX + width / 2) / width
        return super.onInterceptTouchEvent(e)
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        val handled = super.onTouchEvent(e)
        if (e.actionMasked == MotionEvent.ACTION_UP || e.actionMasked == MotionEvent.ACTION_CANCEL) {
            val moved = scrollX - start * width
            val step = if (moved > width / 6) 1 else if (moved < -width / 6) -1 else 0
            show((start + step).coerceIn(0, maxOf(0, pages.childCount - 1)))
        }
        return handled
    }

    override fun fling(velocityX: Int) {}

    fun show(page: Int) {
        post { smoothScrollTo(page * width, 0) }
        onPage(page)
    }
}
