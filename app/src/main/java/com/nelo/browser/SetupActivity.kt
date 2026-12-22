package com.nelo.browser

import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.materialswitch.MaterialSwitch

/** Configurare rapidă: câte un pas, fiecare cu propria animație. */
class SetupActivity : AppCompatActivity() {

    private class Step(val mascot: Mascot, val title: Int, val sub: Int, val build: () -> Unit)

    private lateinit var prefs: Prefs
    private var step = 0
    private lateinit var mascot: MascotView
    private lateinit var title: TextView
    private lateinit var sub: TextView
    private lateinit var counter: TextView
    private lateinit var options: LinearLayout
    private lateinit var next: MaterialButton
    private lateinit var back: MaterialButton

    private val pick = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) Wallpaper.importUri(this, uri)?.let { prefs.wallpaper = it }
        render()
    }

    private val steps: List<Step> by lazy {
        listOf(
            Step(Mascot.POSITION, R.string.su_pos_title, R.string.su_pos_sub, this::stepPosition),
            Step(Mascot.THEME, R.string.su_theme_title, R.string.su_theme_sub, this::stepTheme),
            Step(Mascot.SEARCH, R.string.su_engine_title, R.string.su_engine_sub, this::stepEngine),
            Step(Mascot.LANGUAGE, R.string.su_lang_title, R.string.su_lang_sub, this::stepLanguage),
            Step(Mascot.ACCENT, R.string.su_accent_title, R.string.su_accent_sub, this::stepAccent),
            Step(Mascot.WALLPAPER, R.string.su_wall_title, R.string.su_wall_sub, this::stepWallpaper),
            Step(Mascot.QUICK, R.string.su_tools_title, R.string.su_tools_sub, this::stepTools),
            Step(Mascot.ULTRA, R.string.su_ultra_title, R.string.su_ultra_sub, this::stepUltra),
            Step(Mascot.DESKTOP, R.string.su_desktop_title, R.string.su_desktop_sub, this::stepDesktop),
            Step(Mascot.ONB5, R.string.su_done_title, R.string.su_done_sub, this::stepDone)
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        step = savedInstanceState?.getInt("step") ?: intent.getIntExtra("step", 0)
        val dp = { v: Int -> Ui.dp(this, v) }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(getColor(R.color.bg))
            setPadding(dp(20), dp(16), dp(20), dp(16))
        }
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        counter = TextView(this).apply { setTextColor(getColor(R.color.muted)); textSize = 14f }
        top.addView(counter, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        top.addView(TextView(this).apply {
            text = getString(R.string.su_close); setTextColor(Accent.primary(this@SetupActivity)); textSize = 15f
            setPadding(dp(12), dp(8), dp(4), dp(8)); setOnClickListener { setResult(RESULT_OK); finish() }
        })
        root.addView(top)
        mascot = MascotView(this).apply { tileRadius = dp(36).toFloat() }
        root.addView(mascot, LinearLayout.LayoutParams(dp(200), dp(200)).apply { gravity = Gravity.CENTER_HORIZONTAL; topMargin = dp(8) })
        title = TextView(this).apply { setTextColor(getColor(R.color.ink)); textSize = 24f; setTypeface(typeface, android.graphics.Typeface.BOLD); gravity = Gravity.CENTER }
        sub = TextView(this).apply { setTextColor(getColor(R.color.muted)); textSize = 15f; gravity = Gravity.CENTER }
        root.addView(title, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(14) })
        root.addView(sub, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6); bottomMargin = dp(10) })
        options = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(ScrollView(this).apply { addView(options) }, LinearLayout.LayoutParams(-1, 0, 1f))
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        back = MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = getString(R.string.back); cornerRadius = dp(28); setOnClickListener { if (step > 0) { step--; render() } }
        }
        next = MaterialButton(this).apply {
            cornerRadius = dp(28)
            setOnClickListener { if (step >= steps.size - 1) { setResult(RESULT_OK); finish() } else { step++; render() } }
        }
        row.addView(back, LinearLayout.LayoutParams(0, dp(52), 1f).apply { marginEnd = dp(8) })
        row.addView(next, LinearLayout.LayoutParams(0, dp(52), 1f))
        root.addView(row, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        setContentView(root)
        render()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("step", step)
    }

    override fun onResume() { super.onResume(); mascot.replay(steps[step].mascot) }
    override fun onPause() { mascot.stop(); super.onPause() }

    private fun render() {
        val s = steps[step]
        mascot.play(s.mascot)
        title.setText(s.title); sub.setText(s.sub)
        counter.text = "${step + 1} / ${steps.size}"
        options.removeAllViews()
        s.build()
        Fonts.apply(options, prefs.uiFont)
        back.visibility = if (step == 0) View.INVISIBLE else View.VISIBLE
        next.setText(if (step >= steps.size - 1) R.string.su_finish else R.string.onb_next)
    }

    private fun add(v: View) = options.addView(v)

    private fun choice(title: CharSequence, subText: CharSequence?, selected: Boolean, onClick: () -> Unit) {
        val mark = if (selected) Ui.icon(this, R.drawable.ic_check) else View(this).apply {
            layoutParams = LinearLayout.LayoutParams(Ui.dp(this@SetupActivity, 24), Ui.dp(this@SetupActivity, 24))
        }
        add(Ui.row(this, title, subText, mark, onClick))
    }

    private fun switchRow(title: Int, subText: Int?, checked: Boolean, onChange: (Boolean) -> Unit) {
        val sw = MaterialSwitch(this).apply { isChecked = checked; isClickable = false; isFocusable = false }
        add(Ui.row(this, getString(title), subText?.let { getString(it) }, sw) { val v = !sw.isChecked; sw.isChecked = v; onChange(v) })
    }

    private fun stepPosition() {
        choice(getString(R.string.bar_top), getString(R.string.bar_top_sub), !prefs.barBottom) { prefs.barBottom = false; render() }
        choice(getString(R.string.bar_bottom), getString(R.string.bar_bottom_sub), prefs.barBottom) { prefs.barBottom = true; render() }
    }

    private fun stepTheme() {
        val names = listOf(R.string.theme_system, R.string.theme_light, R.string.theme_dark)
        names.forEachIndexed { i, n -> choice(getString(n), null, prefs.theme.coerceIn(0, 2) == i) { prefs.theme = i; prefs.applyTheme(); render() } }
    }

    private fun stepEngine() {
        for (e in Engine.values()) choice(e.label, null, prefs.engine == e.key) { prefs.engine = e.key; render() }
    }

    private fun stepLanguage() {
        val tags = listOf("en", "ro", "")
        val names = listOf("English", "Română", getString(R.string.lang_system))
        val cur = AppCompatDelegate.getApplicationLocales().toLanguageTags()
        val sel = tags.indexOfFirst { it.isNotEmpty() && cur.startsWith(it) }.let { if (it < 0) 2 else it }
        tags.forEachIndexed { i, tag ->
            choice(names[i], null, sel == i) {
                prefs.langInit = true
                AppCompatDelegate.setApplicationLocales(if (tag.isEmpty()) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(tag))
            }
        }
    }

    private fun stepAccent() {
        val dp = { v: Int -> Ui.dp(this, v) }
        val cur = Accent.index(this)
        for (r in 0 until 2) {
            val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
            for (c in 0 until 4) {
                val i = r * 4 + c; val def = Accent.list[i]
                val dot = View(this).apply {
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL; setColor(def.primary)
                        if (i == cur) setStroke(dp(4), getColor(R.color.ink))
                    }
                    setOnClickListener { prefs.accent = def.key; recreate() }
                }
                line.addView(dot, LinearLayout.LayoutParams(dp(58), dp(58)).apply { setMargins(dp(8), dp(8), dp(8), dp(8)) })
            }
            add(line)
        }
        add(TextView(this).apply {
            text = getString(Accent.list[cur].nameRes); gravity = Gravity.CENTER; textSize = 16f
            setTextColor(getColor(R.color.ink)); setPadding(0, dp(8), 0, dp(8))
        })
    }

    private fun stepWallpaper() {
        choice(getString(R.string.wp_none), null, prefs.wallpaper.isEmpty()) { prefs.wallpaper = ""; render() }
        for ((key, _, label) in Wallpaper.presets) choice(getString(label), null, prefs.wallpaper == "preset:$key") { prefs.wallpaper = "preset:$key"; render() }
        add(Ui.row(this, getString(R.string.wp_gallery), getString(R.string.wp_gallery_sub), Ui.icon(this, R.drawable.ic_chevron)) { pick.launch(arrayOf("image/*")) })
        switchRow(R.string.glass_title, R.string.glass_sub, prefs.glass) { prefs.glass = it }
    }

    private fun stepTools() {
        val on = QuickTools.enabled(prefs)
        for ((id, label) in QuickTools.all) switchRow(label, null, id in on) { QuickTools.set(prefs, id, it) }
    }

    private fun stepUltra() {
        switchRow(R.string.menu_ultra, R.string.menu_ultra_sub, prefs.ultra) { prefs.ultra = it }
        switchRow(R.string.menu_turbo, R.string.menu_turbo_sub, prefs.turbo) { prefs.turbo = it }
    }

    private fun stepDesktop() {
        switchRow(R.string.desktop_default, R.string.desktop_default_sub, prefs.desktopDefault) { prefs.desktopDefault = it }
    }

    private fun stepDone() {
        add(TextView(this).apply {
            text = getString(R.string.su_done_text); setTextColor(getColor(R.color.muted)); textSize = 15f; gravity = Gravity.CENTER
            setPadding(Ui.dp(this@SetupActivity, 12), Ui.dp(this@SetupActivity, 12), Ui.dp(this@SetupActivity, 12), 0)
        })
    }
}
