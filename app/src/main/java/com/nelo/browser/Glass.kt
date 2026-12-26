package com.nelo.browser

import android.content.Context
import android.graphics.Color
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.View
import android.view.WindowManager
import com.google.android.material.bottomsheet.BottomSheetDialog

/**
 * Sticlă mată.
 * - Foile de jos: fundal translucid + blur real în spatele ferestrei (Android 12+).
 * - Pagina din spatele foii: blur real (RenderEffect) cât timp foaia e deschisă (Android 12+).
 * - Barele: fundal translucid cu margine fină (un element nu poate bluriza ce are în spate fără a fi deasupra conținutului).
 * Pe Android 11 și mai vechi efectul e doar translucid, fără blur.
 */
object Glass {
    private fun night(ctx: Context) = Accent.isNight(ctx)

    fun pill(ctx: Context, dark: Boolean = false, radiusDp: Int = 28): GradientDrawable {
        val base = if (dark || night(ctx)) 0xFF2A2A2A.toInt() else 0xFFFFFFFF.toInt()
        return GradientDrawable().apply {
            setColor((base and 0xFFFFFF) or (0xA6 shl 24))
            cornerRadius = Ui.dp(ctx, radiusDp).toFloat()
            setStroke(Ui.dp(ctx, 1), if (night(ctx) || dark) Color.argb(60, 255, 255, 255) else Color.argb(160, 255, 255, 255))
        }
    }

    /** Aspectul foii de jos: translucidă și cu blur în spate, sau opacă dacă sticla e oprită. */
    fun style(ctx: Context, d: BottomSheetDialog, on: Boolean) {
        val sheet = d.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet) ?: return
        val w = d.window
        if (on) {
            w?.setBackgroundDrawableResource(android.R.color.transparent)
            w?.setDimAmount(0.18f)
            if (Build.VERSION.SDK_INT >= 31) w?.setBackgroundBlurRadius(70)
            val base = if (night(ctx)) 0xFF262626.toInt() else 0xFFFFFFFF.toInt()
            val alpha = if (Build.VERSION.SDK_INT >= 31) (if (night(ctx)) 0x99 else 0xB3) else 0xF2
            sheet.background = GradientDrawable().apply {
                setColor((base and 0xFFFFFF) or (alpha shl 24))
                val r = Ui.dp(ctx, 28).toFloat()
                cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f)
                setStroke(Ui.dp(ctx, 1), if (night(ctx)) Color.argb(50, 255, 255, 255) else Color.argb(140, 255, 255, 255))
            }
        }
    }

    /** Blurează pagina din spatele unei foi cât timp foaia e deschisă. */
    fun frostBehind(target: View, sheet: BottomSheetDialog) {
        if (Build.VERSION.SDK_INT < 31) return
        target.setRenderEffect(RenderEffect.createBlurEffect(26f, 26f, Shader.TileMode.CLAMP))
        sheet.window?.decorView?.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {}
            override fun onViewDetachedFromWindow(v: View) {
                target.setRenderEffect(null)
                v.removeOnAttachStateChangeListener(this)
            }
        })
    }
}
