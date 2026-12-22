package com.nelo.browser

import android.content.Context
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import java.io.File

/** Wallpaper-uri pentru pagina principală: ilustrații incluse sau poza ta (statică sau GIF animat). */
object Wallpaper {
    val presets = listOf(
        Triple("mountains", R.drawable.wp_mountains, R.string.wp_mountains),
        Triple("forest", R.drawable.wp_forest, R.string.wp_forest),
        Triple("dunes", R.drawable.wp_dunes, R.string.wp_dunes),
        Triple("ocean", R.drawable.wp_ocean, R.string.wp_ocean),
        Triple("night", R.drawable.wp_night, R.string.wp_night),
        Triple("minimal", R.drawable.wp_minimal, R.string.wp_minimal)
    )

    fun load(ctx: Context, key: String): Drawable? {
        if (key.isEmpty()) return null
        return try {
            if (key.startsWith("preset:")) {
                val id = presets.firstOrNull { it.first == key.removePrefix("preset:") }?.second ?: return null
                ctx.getDrawable(id)
            } else if (key.startsWith("file:")) {
                val f = File(ctx.filesDir, key.removePrefix("file:"))
                if (!f.exists()) return null
                val d = ImageDecoder.decodeDrawable(ImageDecoder.createSource(f)) { dec, info, _ ->
                    val m = maxOf(info.size.width, info.size.height)
                    if (m > 2200) dec.setTargetSampleSize(m / 2200 + 1)
                }
                if (d is AnimatedImageDrawable) { d.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE; d.start() }
                d
            } else null
        } catch (e: Throwable) {
            null
        }
    }

    /** Copiază poza aleasă în spațiul aplicației și întoarce cheia salvată în setări. */
    fun importUri(ctx: Context, uri: Uri): String? = try {
        val mime = ctx.contentResolver.getType(uri) ?: ""
        val ext = when {
            mime.contains("gif") -> "gif"
            mime.contains("webp") -> "webp"
            mime.contains("png") -> "png"
            else -> "jpg"
        }
        ctx.filesDir.listFiles { f -> f.name.startsWith("wallpaper_user") }?.forEach { it.delete() }
        val name = "wallpaper_user_${System.currentTimeMillis()}.$ext"
        val ok = ctx.contentResolver.openInputStream(uri)?.use { i -> File(ctx.filesDir, name).outputStream().use { o -> i.copyTo(o) }; true } ?: false
        if (ok) "file:$name" else null
    } catch (e: Exception) {
        null
    }
}
