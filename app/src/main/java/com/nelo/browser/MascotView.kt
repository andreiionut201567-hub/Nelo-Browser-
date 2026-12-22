package com.nelo.browser

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.widget.FrameLayout
import androidx.core.content.ContextCompat

/**
 * Animațiile mascotei Nelo sunt desenate vectorial (la orice rezoluție, fluid, pe fundal transparent),
 * cu culorile accentului ales. tile = se afișează pe un fundal rotunjit.
 */
enum class Mascot(val res: Int, val tile: Boolean = false) {
    WELCOME(R.raw.nart_welcome),
    SEARCHING(R.raw.nart_searching),
    TURBO(R.raw.nart_turbo),
    ULTRA(R.raw.nart_ultra),
    PRIVACY(R.raw.nart_privacy),
    OFFLINE(R.raw.nart_offline),
    IDLE(R.raw.nart_idle),
    SETTINGS(R.raw.nart_settings, true),
    LANGUAGE(R.raw.nart_language, true),
    SEARCH(R.raw.nart_search, true),
    SECURITY(R.raw.nart_security, true),
    ADBLOCK(R.raw.nart_adblock, true),
    KID(R.raw.nart_kid, true),
    ADULT(R.raw.nart_adult, true),
    FONT(R.raw.nart_font, true),
    INCOGNITO(R.raw.nart_incognito, true),
    LOCK(R.raw.nart_lock, true),
    RISK(R.raw.nart_risk, true),
    MALWARE(R.raw.nart_malware, true),
    GROUPS(R.raw.nart_groups, true),
    DOWNLOAD(R.raw.nart_download, true),
    TRANSLATE(R.raw.nart_translate, true),
    POSITION(R.raw.nart_position, true),
    THEME(R.raw.nart_theme, true),
    ACCENT(R.raw.nart_accent, true),
    WALLPAPER(R.raw.nart_wallpaper, true),
    DESKTOP(R.raw.nart_desktop, true),
    QUICK(R.raw.nart_quick, true),
    SHARE(R.raw.nart_share, true),
    TIMER(R.raw.nart_timer, true),
    APPS(R.raw.nart_apps, true),
    ONB1(R.raw.nart_onb1),
    ONB2(R.raw.nart_onb2),
    ONB3(R.raw.nart_onb3),
    ONB4(R.raw.nart_onb4),
    ONB5(R.raw.nart_onb5)
}

class MascotView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) :
    FrameLayout(context, attrs) {

    private val views = arrayOf(NartView(context), NartView(context))
    private var cur = 0
    private var hasContent = false
    private var current: Mascot? = null
    private var tileOn = false

    var tileRadius: Float = 0f
        set(v) { field = v; refreshTile() }

    init {
        attrs?.let {
            val a = context.obtainStyledAttributes(it, R.styleable.MascotView)
            tileRadius = a.getDimension(R.styleable.MascotView_mascotRadius, 0f)
            a.recycle()
        }
        for (v in views) {
            v.alpha = 0f
            addView(v, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        }
    }

    private fun refreshTile() {
        background = if (tileOn && tileRadius > 0f) {
            GradientDrawable().apply {
                setColor(ContextCompat.getColor(context, R.color.surface))
                cornerRadius = tileRadius
            }
        } else null
    }

    fun play(m: Mascot) {
        if (m == current) return
        val anim = Nart.load(context, m.res) ?: return
        current = m
        tileOn = m.tile
        refreshTile()
        val pal = Accent.palette(context)
        val inc = views[1 - cur]
        val out = views[cur]
        inc.animate().cancel(); out.animate().cancel()
        inc.set(anim, pal)
        // Trecere estompată între animații.
        inc.alpha = 0f
        inc.animate().alpha(1f).setDuration(300).start()
        if (hasContent) out.animate().alpha(0f).setDuration(300).withEndAction { out.set(null, pal) }.start()
        cur = 1 - cur
        hasContent = true
    }

    /** Repornește animația (după ce ecranul a fost oprit). */
    fun replay(m: Mascot) {
        current = null
        play(m)
    }

    fun stop() {
        current = null
        hasContent = false
        val pal = Accent.palette(context)
        for (v in views) { v.animate().cancel(); v.set(null, pal); v.alpha = 0f }
    }

    override fun onDetachedFromWindow() {
        stop()
        super.onDetachedFromWindow()
    }
}
