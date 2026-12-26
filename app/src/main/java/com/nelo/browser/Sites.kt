package com.nelo.browser

/** Comenzi rapide ca site-uri pe pagina principală: adresă, culoare de fundal, inițiale. */
data class Site(val name: String, val url: String, val color: Int, val initials: String)

object Sites {
    val list = listOf(
        Site("Google", "https://www.google.com", 0xFF4285F4.toInt(), "G"),
        Site("Facebook", "https://www.facebook.com", 0xFF1877F2.toInt(), "f"),
        Site("YouTube", "https://www.youtube.com", 0xFFFF0000.toInt(), "YT"),
        Site("X", "https://x.com", 0xFF111111.toInt(), "X"),
        Site("Instagram", "https://www.instagram.com", 0xFFE4405F.toInt(), "IG"),
        Site("Weather", "https://www.accuweather.com", 0xFFF59E0B.toInt(), "W"),
        Site("GitHub", "https://github.com", 0xFF24292F.toInt(), "GH"),
        Site("eBay", "https://www.ebay.com", 0xFFE53238.toInt(), "eB")
    )
}
