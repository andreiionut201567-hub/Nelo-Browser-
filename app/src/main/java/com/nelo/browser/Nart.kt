package com.nelo.browser

import android.content.Context
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.os.SystemClock
import android.util.AttributeSet
import android.view.View
import java.io.DataInputStream
import java.util.zip.GZIPInputStream

/**
 * Animațiile Nelo sunt înregistrate ca vectori (cadre-cheie) și desenate direct pe ecran,
 * interpolat la fiecare cadru al afișajului (60 fps sau mai mult), la orice rezoluție.
 */
class NartOp(val t: Int, val fl: Int, val tag: Int, val a: Int, val v: FloatArray, val s: String)

class NartAnim(val frames: Array<Array<NartOp>>) {
    val sigs = IntArray(frames.size) { i ->
        var h = 17
        for (o in frames[i]) h = h * 31 + (o.t * 7 + o.fl * 3 + o.tag) * 131 + o.v.size * 17 + o.s.hashCode()
        h
    }
    val steps get() = frames.size - 1
}

object Nart {
    const val T_POLY = 0; const val T_LINE = 1; const val T_DISC = 2; const val T_RING = 3; const val T_TEXT = 4
    const val T_DASH = 5; const val T_ELL = 6; const val T_LB = 7; const val T_LE = 8

    private val cache = HashMap<Int, NartAnim>()

    fun load(ctx: Context, resId: Int): NartAnim? {
        cache[resId]?.let { return it }
        return try {
            val a = parse(ctx.resources.openRawResource(resId))
            cache[resId] = a
            a
        } catch (e: Exception) {
            null
        }
    }

    private fun parse(raw: java.io.InputStream): NartAnim {
        val ins = DataInputStream(GZIPInputStream(raw).buffered())
        val magic = ByteArray(4); ins.readFully(magic)
        val nFrames = ins.readUnsignedShort()
        val frames = Array(nFrames) {
            val n = ins.readUnsignedShort()
            Array(n) {
                val t = ins.readUnsignedByte(); val fl = ins.readUnsignedByte(); val tag = ins.readUnsignedByte(); val a = ins.readUnsignedByte()
                fun sv() = ins.readShort() / 8f
                fun uv() = ins.readUnsignedShort() / 8f
                var s = ""
                val v: FloatArray = when (t) {
                    T_POLY -> { val m = ins.readUnsignedShort(); FloatArray(m * 2) { sv() } }
                    T_LINE -> { val w = uv(); val m = ins.readUnsignedShort(); FloatArray(1 + m * 2) { if (it == 0) w else sv() } }
                    T_DISC -> floatArrayOf(sv(), sv(), uv())
                    T_RING -> floatArrayOf(sv(), sv(), uv(), uv())
                    T_TEXT -> {
                        val x = sv(); val y = sv(); val sz = uv(); val len = ins.readUnsignedByte()
                        val b = ByteArray(len); ins.readFully(b); s = String(b, Charsets.UTF_8); floatArrayOf(x, y, sz)
                    }
                    T_DASH -> {
                        val w = uv(); val da = uv(); val ga = uv(); val of = sv(); val m = ins.readUnsignedShort()
                        FloatArray(4 + m * 2) { when (it) { 0 -> w; 1 -> da; 2 -> ga; 3 -> of; else -> sv() } }
                    }
                    T_ELL -> floatArrayOf(sv(), sv(), uv(), uv())
                    T_LB -> floatArrayOf(ins.readShort() / 16f, sv(), sv(), sv(), sv())
                    else -> FloatArray(0)
                }
                NartOp(t, fl, tag, a, v, s)
            }
        }
        return NartAnim(frames)
    }

    // ---------------------------------------------------------------- desenare
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val clearMode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
    private val path = Path()
    private val bounds = RectF(-600f, -600f, 1200f, 1200f)
    private val stack = IntArray(32)

    private fun lerp(a: Float, b: Float, f: Float) = a + (b - a) * f

    private fun setup(p: Paint, o: NartOp, alpha: Int, pal: IntArray) {
        if (o.fl and 1 != 0) { p.xfermode = clearMode; p.color = 0xFF000000.toInt() }
        else { p.xfermode = null; p.color = (pal[o.tag] and 0xFFFFFF) or (alpha.coerceIn(0, 255) shl 24) }
    }

    /** pos = poziția în cadre-cheie, în intervalul [0, steps). */
    fun draw(canvas: Canvas, anim: NartAnim, pos: Float, pal: IntArray) {
        val steps = anim.steps
        var i = pos.toInt().coerceIn(0, steps - 1)
        var f = pos - i
        val j = if (anim.sigs[i] == anim.sigs[i + 1]) i + 1 else { f = 0f; i }
        val fa = anim.frames[i]; val fb = anim.frames[j]
        var sp = 0
        for (k in fa.indices) {
            val a = fa[k]; val b = fb[k]
            val alpha = lerp(a.a.toFloat(), b.a.toFloat(), f).toInt()
            when (a.t) {
                T_LB -> {
                    val needs = alpha < 255 || layerHasClear(fa, k)
                    stack[sp++] = if (needs) canvas.saveLayerAlpha(bounds, alpha) else canvas.save()
                    canvas.translate(lerp(a.v[3], b.v[3], f), lerp(a.v[4], b.v[4], f))
                    val r = lerp(a.v[0], b.v[0], f)
                    if (r != 0f) canvas.rotate(r, lerp(a.v[1], b.v[1], f), lerp(a.v[2], b.v[2], f))
                }
                T_LE -> if (sp > 0) canvas.restoreToCount(stack[--sp])
                T_POLY -> {
                    setup(fill, a, alpha, pal); path.rewind()
                    var q = 0
                    while (q < a.v.size) {
                        val x = lerp(a.v[q], b.v[q], f); val y = lerp(a.v[q + 1], b.v[q + 1], f)
                        if (q == 0) path.moveTo(x, y) else path.lineTo(x, y); q += 2
                    }
                    path.close(); canvas.drawPath(path, fill)
                }
                T_LINE -> {
                    setup(stroke, a, alpha, pal); stroke.strokeWidth = lerp(a.v[0], b.v[0], f); stroke.pathEffect = null; path.rewind()
                    var q = 1
                    while (q < a.v.size) {
                        val x = lerp(a.v[q], b.v[q], f); val y = lerp(a.v[q + 1], b.v[q + 1], f)
                        if (q == 1) path.moveTo(x, y) else path.lineTo(x, y); q += 2
                    }
                    if (a.v.size == 3) path.lineTo(lerp(a.v[1], b.v[1], f) + 0.01f, lerp(a.v[2], b.v[2], f))
                    canvas.drawPath(path, stroke)
                }
                T_DISC -> { setup(fill, a, alpha, pal); canvas.drawCircle(lerp(a.v[0], b.v[0], f), lerp(a.v[1], b.v[1], f), lerp(a.v[2], b.v[2], f), fill) }
                T_RING -> {
                    setup(stroke, a, alpha, pal); val w = lerp(a.v[3], b.v[3], f); stroke.strokeWidth = w; stroke.pathEffect = null
                    canvas.drawCircle(lerp(a.v[0], b.v[0], f), lerp(a.v[1], b.v[1], f), lerp(a.v[2], b.v[2], f) - w / 2f, stroke)
                }
                T_ELL -> {
                    setup(fill, a, alpha, pal); val x = lerp(a.v[0], b.v[0], f); val y = lerp(a.v[1], b.v[1], f)
                    val rx = lerp(a.v[2], b.v[2], f); val ry = lerp(a.v[3], b.v[3], f)
                    canvas.drawOval(x - rx, y - ry, x + rx, y + ry, fill)
                }
                T_TEXT -> {
                    setup(fill, a, alpha, pal); fill.textAlign = Paint.Align.CENTER; fill.isFakeBoldText = true
                    fill.textSize = lerp(a.v[2], b.v[2], f)
                    val fm = fill.fontMetrics
                    canvas.drawText(a.s, lerp(a.v[0], b.v[0], f), lerp(a.v[1], b.v[1], f) - (fm.ascent + fm.descent) / 2f, fill)
                    fill.isFakeBoldText = false
                }
                T_DASH -> {
                    setup(stroke, a, alpha, pal); stroke.strokeWidth = lerp(a.v[0], b.v[0], f)
                    stroke.pathEffect = DashPathEffect(floatArrayOf(a.v[1], a.v[2]), lerp(a.v[3], b.v[3], f)); path.rewind()
                    var q = 4
                    while (q < a.v.size) {
                        val x = lerp(a.v[q], b.v[q], f); val y = lerp(a.v[q + 1], b.v[q + 1], f)
                        if (q == 4) path.moveTo(x, y) else path.lineTo(x, y); q += 2
                    }
                    canvas.drawPath(path, stroke); stroke.pathEffect = null
                }
            }
        }
        while (sp > 0) canvas.restoreToCount(stack[--sp])
        fill.xfermode = null; stroke.xfermode = null
    }

    /** Un strat are nevoie de buffer propriu doar dacă conține operații de decupare. */
    private fun layerHasClear(ops: Array<NartOp>, start: Int): Boolean {
        var depth = 0
        for (k in start + 1 until ops.size) {
            val o = ops[k]
            if (o.t == T_LB) depth++
            else if (o.t == T_LE) { if (depth == 0) return false; depth-- }
            else if (depth == 0 && (o.fl and 1) != 0) return true
        }
        return false
    }
}

/** View care redă o animație Nelo în buclă, cu paleta (accent + temă) primită de la aplicație. */
class NartView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {
    private var anim: NartAnim? = null
    private var t0 = 0L
    var loopMs = 2400L
    private var pal = IntArray(8)
    private val sceneRect = RectF()

    fun set(a: NartAnim?, palette: IntArray) {
        anim = a; pal = palette; t0 = SystemClock.uptimeMillis(); invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val a = anim ?: return
        val side = minOf(width, height).toFloat()
        val s = side / 512f
        canvas.save()
        canvas.translate((width - side) / 2f, (height - side) / 2f)
        canvas.scale(s, s)
        val el = (SystemClock.uptimeMillis() - t0) % loopMs
        Nart.draw(canvas, a, el.toFloat() / loopMs * a.steps, pal)
        canvas.restore()
        postInvalidateOnAnimation()
    }
}
