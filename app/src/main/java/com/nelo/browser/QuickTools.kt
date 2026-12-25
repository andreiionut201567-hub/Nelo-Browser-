package com.nelo.browser

/** Uneltele rapide: id, nume, iconiță. Apar ca pastile pe pagina principală și în panoul „Unelte rapide”. */
object QuickTools {
    val all: List<Triple<String, Int, Int>> = listOf(
        Triple("bookmarks", R.string.qt_bookmarks, R.drawable.i_bookmark),
        Triple("blocked", R.string.qt_blocked, R.drawable.i_block),
        Triple("downloads", R.string.menu_downloads, R.drawable.i_download),
        Triple("share", R.string.qt_share, R.drawable.i_share),
        Triple("screenshot", R.string.qt_screenshot, R.drawable.i_camera),
        Triple("desktop", R.string.menu_desktop, R.drawable.i_desktop),
        Triple("incognito", R.string.new_incognito, R.drawable.i_incognito),
        Triple("ultra", R.string.menu_ultra, R.drawable.i_bolt),
        Triple("translate", R.string.menu_translate, R.drawable.i_translate),
        Triple("notes", R.string.qt_notes, R.drawable.i_notes),
        Triple("split", R.string.qt_split, R.drawable.i_split),
        Triple("timer", R.string.qt_timed_tab, R.drawable.i_timer),
        Triple("panic", R.string.qt_panic, R.drawable.i_alert),
        Triple("settings", R.string.menu_settings, R.drawable.i_gear)
    )

    fun enabled(p: Prefs): List<String> = p.quickTools.split(',').filter { id -> all.any { it.first == id } }
    fun set(p: Prefs, id: String, on: Boolean) {
        val cur = enabled(p).toMutableList()
        if (on && id !in cur) cur.add(id)
        if (!on) cur.remove(id)
        p.quickTools = all.map { it.first }.filter { it in cur }.joinToString(",")
    }
}
