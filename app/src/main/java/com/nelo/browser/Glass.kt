package com.nelo.browser

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.View
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog

/**
 * Sticlă mată.
 * Foaia de jos desenează ca fundal o copie blurată a ecranului din spatele ei, aliniată cu poziția foii,
 * deci blur-ul apare doar în foaie, iar pagina din jur rămâne clară. Merge de la Android 10 în sus.
 * Barele sunt doar translucide.
 */
object Glass {
    private const val SCALE = 8

    private fun night(ctx: Context) = Accent.isNight(ctx)

    fun pill(ctx: Context, dark: Boolean = false, radiusDp: Int = 28): GradientDrawable {
        val base = if (dark || night(ctx)) 0xFF2A2A2A.toInt() else 0xFFFFFFFF.toInt()
        return GradientDrawable().apply {
            setColor((base and 0xFFFFFF) or (0xA6 shl 24))
            cornerRadius = Ui.dp(ctx, radiusDp).toFloat()
            setStroke(Ui.dp(ctx, 1), if (night(ctx) || dark) Color.argb(60, 255, 255, 255) else Color.argb(160, 255, 255, 255))
        }
    }

    fun style(activity: Activity, d: BottomSheetDialog, on: Boolean) {
        if (!on) return
        val sheet = d.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet) ?: return
        d.window?.setBackgroundDrawableResource(android.R.color.transparent)
        d.window?.setDimAmount(0.25f)
        val frost = Frost(activity, sheet)
        sheet.backgroundTintList = null
        sheet.background = frost
        // Fundalul se redesenează cât tragi foaia, ca blur-ul să rămână aliniat cu pagina din spate.
        d.behavior.addBottomSheetCallback(object : BottomSheetBehavior.BottomSheetCallback() {
            override fun onStateChanged(bottomSheet: View, newState: Int) { bottomSheet.invalidate() }
            override fun onSlide(bottomSheet: View, slideOffset: Float) { bottomSheet.invalidate() }
        })
        snapshot(activity) { frost.backdrop = it; sheet.invalidate() }
    }

    /** Copie mică a ferestrei aplicației (fără foaie), apoi blurată. */
    private fun snapshot(activity: Activity, done: (Bitmap) -> Unit) {
        val decor = activity.window.decorView
        if (decor.width < SCALE || decor.height < SCALE) return
        val bmp = Bitmap.createBitmap(decor.width / SCALE, decor.height / SCALE, Bitmap.Config.ARGB_8888)
        try {
            PixelCopy.request(activity.window, bmp, { result ->
                if (result == PixelCopy.SUCCESS) done(blur(bmp))
            }, Handler(Looper.getMainLooper()))
        } catch (_: Exception) {
            // Fără captură (ex. fereastră securizată): foaia rămâne aproape opacă.
        }
    }

    /** Box blur în trei treceri, aproape de un blur gaussian. */
    private fun blur(bmp: Bitmap, radius: Int = 3): Bitmap {
        val w = bmp.width
        val h = bmp.height
        var src = IntArray(w * h)
        var dst = IntArray(w * h)
        bmp.getPixels(src, 0, w, 0, 0, w, h)
        fun pass(horizontal: Boolean) {
            val lines = if (horizontal) h else w
            val length = if (horizontal) w else h
            val count = radius * 2 + 1
            for (line in 0 until lines) {
                fun index(i: Int): Int {
                    val p = i.coerceIn(0, length - 1)
                    return if (horizontal) line * w + p else p * w + line
                }
                var r = 0; var g = 0; var b = 0
                for (i in -radius..radius) {
                    val c = src[index(i)]
                    r += (c shr 16) and 0xFF; g += (c shr 8) and 0xFF; b += c and 0xFF
                }
                for (i in 0 until length) {
                    dst[index(i)] = (0xFF shl 24) or ((r / count) shl 16) or ((g / count) shl 8) or (b / count)
                    val add = src[index(i + radius + 1)]
                    val sub = src[index(i - radius)]
                    r += ((add shr 16) and 0xFF) - ((sub shr 16) and 0xFF)
                    g += ((add shr 8) and 0xFF) - ((sub shr 8) and 0xFF)
                    b += (add and 0xFF) - (sub and 0xFF)
                }
            }
            val t = src; src = dst; dst = t
        }
        repeat(3) { pass(true); pass(false) }
        bmp.setPixels(src, 0, w, 0, 0, w, h)
        return bmp
    }

    private class Frost(private val activity: Activity, private val host: View) : Drawable() {
        var backdrop: Bitmap? = null
        private val dark = night(activity)
        private val radius = Ui.dp(activity, 28).toFloat()
        private val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        private val tintPaint = Paint()
        private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = Ui.dp(activity, 1).toFloat()
            color = if (dark) Color.argb(50, 255, 255, 255) else Color.argb(140, 255, 255, 255)
        }
        private val path = Path()

        override fun draw(canvas: Canvas) {
            val area = RectF(bounds)
            path.reset()
            path.addRoundRect(area, floatArrayOf(radius, radius, radius, radius, 0f, 0f, 0f, 0f), Path.Direction.CW)
            canvas.save()
            canvas.clipPath(path)
            val bmp = backdrop
            if (bmp != null) {
                val decor = activity.window.decorView
                val mine = IntArray(2).also { host.getLocationOnScreen(it) }
                val root = IntArray(2).also { decor.getLocationOnScreen(it) }
                val x = (root[0] - mine[0]).toFloat()
                val y = (root[1] - mine[1]).toFloat()
                canvas.drawBitmap(bmp, null, RectF(x, y, x + decor.width, y + decor.height), bitmapPaint)
            }
            val base = if (dark) 0x262626 else 0xFFFFFF
            val alpha = if (bmp == null) 0xF5 else if (dark) 0x99 else 0xB3
            tintPaint.color = (alpha shl 24) or base
            canvas.drawRect(area, tintPaint)
            canvas.restore()
            canvas.drawPath(path, strokePaint)
        }

        override fun setAlpha(alpha: Int) {}
        override fun setColorFilter(colorFilter: ColorFilter?) {}
        @Suppress("OVERRIDE_DEPRECATION")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }
}
