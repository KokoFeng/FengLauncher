package com.feng.ios27launcher.core

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable

data class AppInfo(val label: String, val component: ComponentName, val icon: Drawable)

object AppDiscovery {
    fun load(context: Context): List<AppInfo> {
        val pm = context.packageManager
        val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(query, 0)
            .filter { it.activityInfo.packageName != context.packageName }
            .map {
                val component = ComponentName(it.activityInfo.packageName, it.activityInfo.name)
                AppInfo(it.loadLabel(pm).toString(), component, it.loadIcon(pm))
            }
            .sortedBy { it.label.lowercase() }
    }

    /** Aplikasi bawaan HP untuk Dock: telepon, browser, pesan, musik. */
    fun dockApps(context: Context, apps: List<AppInfo>): List<AppInfo> {
        val main = { category: String -> Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, category) }
        val intents = listOf(
            Intent(Intent.ACTION_DIAL),
            main(Intent.CATEGORY_APP_BROWSER),
            main(Intent.CATEGORY_APP_MESSAGING),
            main(Intent.CATEGORY_APP_MUSIC)
        )
        return intents.mapNotNull { intent ->
            val pkg = context.packageManager.resolveActivity(intent, 0)?.activityInfo?.packageName
            apps.firstOrNull { it.component.packageName == pkg }
        }.distinct()
    }
}
