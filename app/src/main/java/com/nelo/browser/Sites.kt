package com.nelo.browser

/** Comenzi rapide ca site-uri pe pagina principală: adresă, logo, nume. */
data class Site(val name: String, val url: String, val icon: Int)

object Sites {
    val list = listOf(
        Site("Google", "https://www.google.com", R.drawable.site_google),
        Site("Facebook", "https://www.facebook.com", R.drawable.site_facebook),
        Site("YouTube", "https://www.youtube.com", R.drawable.site_youtube),
        Site("X", "https://x.com", R.drawable.site_x),
        Site("Instagram", "https://www.instagram.com", R.drawable.site_instagram),
        Site("Weather", "https://www.accuweather.com", R.drawable.site_weather),
        Site("GitHub", "https://github.com", R.drawable.site_github),
        Site("eBay", "https://www.ebay.com", R.drawable.site_ebay)
    )
}
