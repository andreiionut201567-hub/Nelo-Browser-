package com.nelo.browser

/** Lista uneltelor rapide (afișate pe pagina principală și în panoul „Unelte rapide”). */
object QuickTools {
    val all = listOf(
        "bookmarks" to R.string.qt_bookmarks,
        "blocked" to R.string.qt_blocked,
        "downloads" to R.string.menu_downloads,
        "share" to R.string.qt_share,
        "screenshot" to R.string.qt_screenshot,
        "desktop" to R.string.menu_desktop,
        "incognito" to R.string.new_incognito,
        "ultra" to R.string.menu_ultra,
        "translate" to R.string.menu_translate,
        "notes" to R.string.qt_notes,
        "split" to R.string.qt_split,
        "timer" to R.string.qt_timed_tab,
        "panic" to R.string.qt_panic,
        "settings" to R.string.menu_settings
    )

    fun enabled(p: Prefs): List<String> = p.quickTools.split(',').filter { id -> all.any { it.first == id } }
    fun set(p: Prefs, id: String, on: Boolean) {
        val cur = enabled(p).toMutableList()
        if (on && id !in cur) cur.add(id)
        if (!on) cur.remove(id)
        // păstrăm ordinea din listă
        p.quickTools = all.map { it.first }.filter { it in cur }.joinToString(",")
    }
}
