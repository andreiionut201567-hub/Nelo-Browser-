package com.nelo.browser

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.View
import com.google.android.material.bottomsheet.BottomSheetDialog

/** Efectul „sticlă mată”: suprafețe translucide cu margine fină; pe Android 12+ și blur real în spatele panourilor. */
object Glass {
    fun pill(ctx: Context, dark: Boolean = false, radiusDp: Int = 28): GradientDrawable {
        val night = Accent.isNight(ctx)
        val base = if (dark) 0xFF1D2433.toInt() else ctx.getColor(R.color.surface)
        return GradientDrawable().apply {
            setColor((base and 0xFFFFFF) or (0xB4 shl 24))
            cornerRadius = Ui.dp(ctx, radiusDp).toFloat()
            setStroke(Ui.dp(ctx, 1), if (night || dark) Color.argb(70, 255, 255, 255) else Color.argb(150, 255, 255, 255))
        }
    }

    fun sheet(d: BottomSheetDialog) {
        if (Build.VERSION.SDK_INT >= 31) d.window?.setBackgroundBlurRadius(70)
        d.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)?.background?.alpha = 215
    }
}
