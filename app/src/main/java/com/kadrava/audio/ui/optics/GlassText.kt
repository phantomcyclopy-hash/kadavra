package com.kadrava.audio.ui.optics

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import kotlin.math.ceil
import kotlin.math.max

/**
 * 0.52.2: a name drawn in glass letters ([GlassName]'s recipe) in the rounded Fredoka face (SIL OFL 1.1, bundled in
 * assets/fonts with its licence). The letters' outline is taken as a path and drawn in layers: shadow, tinted body, the
 * colour at the thick edges, the bevel's light and shade, the sheen, light caught at the bottom, the iridescent rim and a
 * hairline of light. It is drawn once into a bitmap with a software canvas — blurred strokes are then the same on every
 * Android version (the screen's own drawing blurs them only from Android 9) and nothing is redrawn per frame.
 */
object GlassText {
    const val FONT = "fonts/Fredoka-Bold.ttf"

    @Volatile private var face: Typeface? = null

    /** The bundled face, loaded once; the system's bold if the file cannot be read. */
    fun typeface(ctx: android.content.Context): Typeface = face ?: (try { Typeface.createFromAsset(ctx.assets, FONT) } catch (_: Throwable) { Typeface.DEFAULT_BOLD }).also { face = it }

    /** The width of [text] per em of letter size. */
    fun widthPerEm(text: String, tf: Typeface): Float {
        val p = Paint(Paint.ANTI_ALIAS_FLAG); p.typeface = tf; p.textSize = 100f
        return p.measureText(text) / 100f
    }

    /** [text] shortened with "…" until it is at most [maxPerEm] em wide (at least one letter). */
    fun shorten(text: String, tf: Typeface, maxPerEm: Float): String {
        if (widthPerEm(text, tf) <= maxPerEm) return text
        var n = text.length - 1
        while (n > 1 && widthPerEm(text.take(n).trimEnd() + "…", tf) > maxPerEm) n--
        return text.take(n).trimEnd() + "…"
    }

    /** [text] in glass letters of [em] px, tinted by [rgb]; null when there is nothing to draw. */
    fun render(text: String, rgb: Int, em: Float, tf: Typeface): Bitmap? {
        if (text.isBlank() || !(em >= 4f)) return null
        val g = GlassName
        val p = Paint(Paint.ANTI_ALIAS_FLAG); p.typeface = tf; p.textSize = em
        val pad = g.PAD * em
        val bw = ceil(p.measureText(text) + 2 * pad).toInt().coerceIn(1, 4096)
        val bh = ceil(1.7f * em).toInt().coerceIn(1, 1024)
        val r = Rect(); p.getTextBounds(text, 0, text.length, r)
        val baseline = (bh - r.height()) / 2f - r.top
        val glyph = Path(); p.getTextPath(text, 0, text.length, pad, baseline, glyph)
        val b = RectF(); glyph.computeBounds(b, true)
        if (b.height() <= 0f) return null
        val bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        fun blur(sigmaEm: Float) = if (sigmaEm <= 0f) null else BlurMaskFilter(max(0.5f, 1.7f * sigmaEm * em), BlurMaskFilter.Blur.NORMAL)
        fun vertical(y0: Float, y1: Float, colors: IntArray) = LinearGradient(0f, y0, 0f, y1, colors, null, Shader.TileMode.CLAMP)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        val line = Paint(Paint.ANTI_ALIAS_FLAG); line.style = Paint.Style.STROKE; line.strokeJoin = Paint.Join.ROUND; line.strokeCap = Paint.Cap.ROUND
        /** A layer drawn moved by the step's offset; [k] = (stroke width, blur sigma, dx, dy) in em, width 0: filled. */
        fun layer(k: FloatArray, color: Int, shader: Shader? = null, path: Path = glyph) {
            val pt = if (k[0] > 0f) line else fill
            pt.strokeWidth = k[0] * em; pt.color = color; pt.shader = shader; pt.maskFilter = blur(k[1])
            c.save(); c.translate(k[2] * em, k[3] * em); c.drawPath(path, pt); c.restore()
            pt.shader = null; pt.maskFilter = null
        }
        val h = b.height()
        val body = g.body(rgb); val edge = g.edge(rgb); val deep = g.deep(rgb)
        // 1 the shadow under it; 2 the clear body, tinted, deeper below
        layer(g.SHADOW, 0x8C000000.toInt())
        layer(floatArrayOf(0f, 0f, 0f, 0f), -1, vertical(b.top, b.bottom, body))
        // inside the letters only
        c.save(); c.clipPath(glyph)
        // 3 the colour where the glass is thick; 4 the bevel: light above left, shade below right
        layer(g.EDGE, g.withAlpha(edge, 0xF2))
        layer(g.BEVEL_LIGHT, 0xBFFFFFFF.toInt())
        layer(g.BEVEL_SHADE, g.withAlpha(g.scale(deep, 0.5f), 0x8C))
        // 5 the sheen: the letters ∩ the letters moved down, white fading by SHEEN_DEPTH of their height
        val sheen = Path(glyph); val down = Path(glyph); down.offset(0f, g.SHEEN_DROP * em); sheen.op(down, Path.Op.INTERSECT)
        layer(floatArrayOf(0f, 0.0075f, 0f, 0f), -1, vertical(b.top, b.top + g.SHEEN_DEPTH * h, intArrayOf(0xD9FFFFFF.toInt(), 0x00FFFFFF)), sheen)
        // 6 light caught at the bottom edge
        layer(g.CAUSTIC, -1, vertical(b.top + 0.6f * h, b.bottom, intArrayOf(g.withAlpha(edge, 0), g.withAlpha(edge, 0xB3))))
        c.restore()
        // 7 the iridescent rim; 8 a hairline of light along the top
        val rim = g.rim(rgb).map { g.withAlpha(it, 0xE6) }.toIntArray()
        layer(floatArrayOf(g.RIM_WIDTH, 0f, 0f, 0f), -1, LinearGradient(b.left, 0f, b.right, 0f, rim, null, Shader.TileMode.CLAMP))
        layer(floatArrayOf(g.HAIRLINE_WIDTH, 0f, 0f, 0f), -1, vertical(b.top, b.top + 0.5f * h, intArrayOf(0x59FFFFFF, 0x00FFFFFF)))
        return bmp
    }
}
