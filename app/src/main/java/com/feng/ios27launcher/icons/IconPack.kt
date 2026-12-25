package com.feng.ios27launcher.icons

import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.graphics.drawable.Drawable
import android.util.Xml
import org.xmlpull.v1.XmlPullParser

/** Membaca icon pack format umum (appfilter.xml). */
class IconPack(context: Context, private val name: String) {
    private val res: Resources = context.packageManager.getResourcesForApplication(name)
    private val map = HashMap<String, String>()

    init {
        val id = res.getIdentifier("appfilter", "xml", name)
        if (id != 0) read(res.getXml(id))
        else res.assets.open("appfilter.xml").use { stream ->
            read(Xml.newPullParser().apply { setInput(stream, null) })
        }
    }

    private fun read(parser: XmlPullParser) {
        while (parser.next() != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType != XmlPullParser.START_TAG || parser.name != "item") continue
            val component = parser.getAttributeValue(null, "component") ?: continue
            val drawable = parser.getAttributeValue(null, "drawable") ?: continue
            map.putIfAbsent(component.substringAfter('{').substringBefore('}'), drawable)
        }
    }

    fun icon(component: String): Drawable? {
        val drawable = map[component] ?: return null
        var id = res.getIdentifier(drawable, "drawable", name)
        if (id == 0) id = res.getIdentifier(drawable, "mipmap", name)
        return if (id == 0) null else res.getDrawable(id, null)
    }

    companion object {
        val ACTIONS = listOf("org.adw.launcher.THEMES", "com.novalauncher.THEME")

        /** Daftar icon pack terpasang: paket ke nama. */
        fun installed(context: Context): List<Pair<String, String>> {
            val pm = context.packageManager
            return ACTIONS.flatMap { pm.queryIntentActivities(Intent(it), 0) }
                .map { it.activityInfo.packageName to it.activityInfo.applicationInfo.loadLabel(pm).toString() }
                .distinctBy { it.first }
        }
    }
}
