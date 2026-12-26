package com.nelo.browser

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter

/** Culorile de accent (premium) și paleta cu care sunt desenate animațiile. */
object Accent {
    class Def(val key: String, val nameRes: Int, val primary: Int, val light: Int, val deep: Int)
    private fun c(h: Long) = (0xFF000000L or h).toInt()
    val list = listOf(
        Def("royal", R.string.acc_royal, c(0x005FFA), c(0x38BDF8), c(0x6366F1)),
        Def("emerald", R.string.acc_emerald, c(0x00875A), c(0x34D399), c(0x0F766E)),
        Def("amethyst", R.string.acc_amethyst, c(0x7C3AED), c(0xA78BFA), c(0x4F46E5)),
        Def("rosegold", R.string.acc_rosegold, c(0xB4536B), c(0xF0A3B5), c(0x8E3B55)),
        Def("gold", R.string.acc_gold, c(0x9A6B0F), c(0xE8C873), c(0x7A5410)),
        Def("ruby", R.string.acc_ruby, c(0xB91C3C), c(0xFB7185), c(0x881337)),
        Def("jade", R.string.acc_jade, c(0x0E7C86), c(0x2DD4BF), c(0x155E75)),
        Def("platinum", R.string.acc_platinum, c(0x5B6B84), c(0x94A3B8), c(0x334155))
    )
    val styles = intArrayOf(0, R.style.NeloAccent1, R.style.NeloAccent2, R.style.NeloAccent3, R.style.NeloAccent4, R.style.NeloAccent5, R.style.NeloAccent6, R.style.NeloAccent7)

    fun index(ctx: Context): Int {
        val k = Prefs(ctx).accent
        return list.indexOfFirst { it.key == k }.coerceAtLeast(0)
    }

    fun def(ctx: Context): Def = list[index(ctx)]
    fun primary(ctx: Context): Int = def(ctx).primary
    fun isNight(ctx: Context) = (ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    /** Culoare deschisă, pentru fundaluri selectate. */
    fun soft(ctx: Context): Int {
        val p = primary(ctx); val base = if (isNight(ctx)) 0xFF121212.toInt() else Color.WHITE; val k = if (isNight(ctx)) 0.22f else 0.12f
        fun m(a: Int, b: Int) = (a * k + b * (1 - k)).toInt()
        return Color.rgb(m(Color.red(p), Color.red(base)), m(Color.green(p), Color.green(base)), m(Color.blue(p), Color.blue(base)))
    }

    /** Paleta animațiilor: albastru → accent, cyan → nuanța deschisă, indigo → nuanța închisă. */
    fun palette(ctx: Context): IntArray {
        val d = def(ctx); val night = isNight(ctx)
        return intArrayOf(d.primary, d.light, d.deep, Color.WHITE, 0xFFF59E0B.toInt(), 0xFFEF4444.toInt(), 0xFF94A3B8.toInt(),
            if (night) Color.BLACK else 0xFF6E7D91.toInt())
    }

    /** Filtru care mută albastrul Nelo (0,95,250) în culoarea de accent; albul rămâne alb. */
    fun logoFilter(ctx: Context): ColorMatrixColorFilter? {
        val d = def(ctx)
        if (d.key == "royal") return null
        val b0 = floatArrayOf(0f, 95f / 255f, 250f / 255f)
        val t = floatArrayOf(Color.red(d.primary) / 255f, Color.green(d.primary) / 255f, Color.blue(d.primary) / 255f)
        // A = [b0 | alb | (1,0,0)], B = [t | alb | (1,0,0)] (coloane); M = B * inv(A)
        val a = arrayOf(floatArrayOf(b0[0], 1f, 1f), floatArrayOf(b0[1], 1f, 0f), floatArrayOf(b0[2], 1f, 0f))
        val b = arrayOf(floatArrayOf(t[0], 1f, 1f), floatArrayOf(t[1], 1f, 0f), floatArrayOf(t[2], 1f, 0f))
        val det = a[0][0] * (a[1][1] * a[2][2] - a[1][2] * a[2][1]) - a[0][1] * (a[1][0] * a[2][2] - a[1][2] * a[2][0]) + a[0][2] * (a[1][0] * a[2][1] - a[1][1] * a[2][0])
        if (kotlin.math.abs(det) < 1e-6f) return null
        val inv = Array(3) { FloatArray(3) }
        inv[0][0] = (a[1][1] * a[2][2] - a[1][2] * a[2][1]) / det
        inv[0][1] = (a[0][2] * a[2][1] - a[0][1] * a[2][2]) / det
        inv[0][2] = (a[0][1] * a[1][2] - a[0][2] * a[1][1]) / det
        inv[1][0] = (a[1][2] * a[2][0] - a[1][0] * a[2][2]) / det
        inv[1][1] = (a[0][0] * a[2][2] - a[0][2] * a[2][0]) / det
        inv[1][2] = (a[0][2] * a[1][0] - a[0][0] * a[1][2]) / det
        inv[2][0] = (a[1][0] * a[2][1] - a[1][1] * a[2][0]) / det
        inv[2][1] = (a[0][1] * a[2][0] - a[0][0] * a[2][1]) / det
        inv[2][2] = (a[0][0] * a[1][1] - a[0][1] * a[1][0]) / det
        val m = FloatArray(20)
        for (i in 0 until 3) for (j in 0 until 3) m[i * 5 + j] = b[i][0] * inv[0][j] + b[i][1] * inv[1][j] + b[i][2] * inv[2][j]
        m[18] = 1f
        return ColorMatrixColorFilter(ColorMatrix(m))
    }
}
