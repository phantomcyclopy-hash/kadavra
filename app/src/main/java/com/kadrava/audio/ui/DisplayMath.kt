package com.kadrava.audio.ui

/** 1.5.5: the choices of the gear's Screen and Safe area pages and the colour matrices of the themes (no Android in here: [Display] applies them). */
object DisplayMath {
    /** The corner choices, in the order the list shows them. */
    val CORNERS = listOf("auto", "square", "slight", "rounded", "round")

    /** The radius of a corner choice; "auto" is the screen's own corner ([screenCorner], in dp) less the app's margin; in dp. */
    fun cornerOf(choice: String, screenCorner: Float?): Float = when (choice) {
        "square" -> 4f
        "slight" -> 12f
        "round" -> 32f
        "auto" -> screenCorner?.let { (it - 6f).coerceIn(4f, 40f) } ?: 20f
        else -> 20f
    }

    /** The scaling choices. */
    val SCALES = listOf(0.8f, 0.9f, 1f, 1.1f, 1.25f)

    /** The safe area's choices, in dp. */
    val MARGINS = listOf(0, 4, 8, 12, 16, 24, 32, 48)

    val ORIENTATIONS = listOf("auto", "upright", "sideways")
    /**
     * 1.5.6: the themes, in the order the list shows them. "black" is the app as designed (the list calls it Kadavra);
     * "negative" is 1.5.5's "light" (the lightness turned over, every colour with it); "white", "celeste" and "dorfic" are
     * drawn by a tone ([TONES]) that keeps the colours. 1.5.5's dark grey is gone.
     */
    val THEMES = listOf("black", "negative", "white", "celeste", "dorfic")

    /** A theme by its saved name (1.5.5's "light" is the negative; its "grey", and an unknown name, the Kadavra one). */
    fun themeOf(saved: String): String = when (saved) { "light" -> "negative"; in THEMES -> saved; else -> "black" }

    /** Does [theme] draw dark things on a light ground (the bars' icons dark, the identity colours as they are)? */
    fun isLight(theme: String): Boolean = themeOf(theme) in setOf("negative", "white", "celeste", "dorfic")

    /**
     * 1.5.6: a tone — how a theme redraws the black design. Each grey of the design (by its lightness L, sRGB, Rec. 709) goes
     * to the colour of a ramp ([pos] → [cols]): the black ground, the panels a step above it, the lit keys around 0.23, the
     * thin rims around 0.4, the dim words around 0.56, the words at 1. A colour keeps its own hue: lightly coloured pixels
     * (glows, tints) carry their colour ([tint]) onto the ramp's grey; strongly coloured ones (the dots, the meters, the
     * marks: chroma from [w0] to [w1]) stay as they are, only darkened where they would be lighter than [cap] — so each still
     * stands out on the light ground, and each still differs from the others.
     */
    class Tone(val pos: FloatArray, val cols: IntArray, val cap: Float, val tint: Float, val w0: Float, val w1: Float)

    private val RAMP = floatArrayOf(0f, 0.03f, 0.10f, 0.23f, 0.40f, 0.56f, 0.80f, 1f)

    val TONES: Map<String, Tone> = mapOf(
        // white: a clean light grey ground, white panels, graphite words; every colour as it was
        "white" to Tone(RAMP, intArrayOf(0xF2F2F5, 0xFDFDFE, 0xEBEBEF, 0xC6C6CE, 0x9898A0, 0x6B6B73, 0x2D2D32, 0x0F0F11), 0.50f, 0.9f, 0.22f, 0.55f),
        // celeste: a calm, soft blue ground, frosted panels, lit keys a clear sky blue, navy words
        "celeste" to Tone(RAMP, intArrayOf(0xB4CDE3, 0xDDEBF7, 0xC8DCEE, 0x86AED3, 0x5D86AE, 0x3E6082, 0x1A3550, 0x0A1F33), 0.45f, 0.9f, 0.22f, 0.55f),
        // dorfic: warm white, orange light in the lit keys and the rims, near-black words
        "dorfic" to Tone(RAMP, intArrayOf(0xEEEAE4, 0xFBFAF7, 0xF3E7DB, 0xF5A35A, 0xE8731F, 0x7A5843, 0x2B1E15, 0x120C08), 0.50f, 0.9f, 0.22f, 0.55f),
    )

    private fun ch(c: Int, i: Int) = ((c shr (16 - 8 * i)) and 0xFF) / 255f

    private fun smooth(a: Float, b: Float, x: Float): Float { val t = ((x - a) / (b - a)).coerceIn(0f, 1f); return t * t * (3f - 2f * t) }

    /** [rgb] (sRGB, 0..1) as [theme]'s tone draws it — what the shader ([shaderSource]) does to each pixel. */
    fun tone(theme: String, rgb: FloatArray): FloatArray {
        val t = TONES[themeOf(theme)] ?: return rgb
        val l = 0.2126f * rgb[0] + 0.7152f * rgb[1] + 0.0722f * rgb[2]
        val chroma = maxOf(rgb[0], rgb[1], rgb[2]) - minOf(rgb[0], rgb[1], rgb[2])
        val n = FloatArray(3) { ch(t.cols[0], it) }
        for (i in 0 until t.pos.size - 1) {
            val f = ((l - t.pos[i]) / (t.pos[i + 1] - t.pos[i])).coerceIn(0f, 1f)
            for (k in 0 until 3) n[k] += (ch(t.cols[i + 1], k) - n[k]) * f
        }
        val cap = minOf(1f, t.cap / maxOf(l, 1e-4f))
        val w = smooth(t.w0, t.w1, chroma)
        return FloatArray(3) { k -> ((n[k] + (rgb[k] - l) * t.tint) * (1f - w) + rgb[k] * cap * w).coerceIn(0f, 1f) }
    }

    private fun f(v: Float) = "%.5f".format(java.util.Locale.ROOT, v)
    private fun col(c: Int) = "float3(${f(ch(c, 0))}, ${f(ch(c, 1))}, ${f(ch(c, 2))})"

    /**
     * The AGSL shader (Android 13 and later) that draws [theme]'s tone over the whole window, or null for a theme without
     * one. The ramp is written into the code (no uniform arrays); the colour is read in sRGB whatever the window's working
     * space (toLinearSrgb, then the sRGB curve), as [tone] reads it.
     */
    fun shaderSource(theme: String): String? {
        val t = TONES[themeOf(theme)] ?: return null
        val ramp = StringBuilder()
        for (i in 0 until t.pos.size - 1)
            ramp.append("    n = mix(n, ${col(t.cols[i + 1])}, clamp((l - ${f(t.pos[i])}) / ${f(t.pos[i + 1] - t.pos[i])}, 0.0, 1.0));\n")
        return """
uniform shader content;
float3 enc(float3 v) { return mix(v * 12.92, 1.055 * pow(v, float3(1.0 / 2.4)) - 0.055, step(float3(0.0031308), v)); }
float3 dec(float3 v) { return mix(v / 12.92, pow((v + 0.055) / 1.055, float3(2.4)), step(float3(0.04045), v)); }
half4 main(float2 p) {
    half4 px = content.eval(p);
    float a = float(px.a);
    if (a <= 0.0001) { return px; }
    float3 c = enc(clamp(float3(toLinearSrgb(half3(px.rgb / px.a))), 0.0, 1.0));
    float l = dot(c, float3(0.2126, 0.7152, 0.0722));
    float chroma = max(c.r, max(c.g, c.b)) - min(c.r, min(c.g, c.b));
    float3 n = ${col(t.cols[0])};
${'$'}RAMP
    float3 tinted = n + (c - l) * ${f(t.tint)};
    float3 kept = c * min(1.0, ${f(t.cap)} / max(l, 0.0001));
    float3 o = clamp(mix(tinted, kept, smoothstep(${f(t.w0)}, ${f(t.w1)}, chroma)), 0.0, 1.0);
    half3 outc = fromLinearSrgb(half3(dec(o)));
    return half4(outc * px.a, px.a);
}
""".trimIndent().replace("${'$'}RAMP", ramp.toString().trimEnd('\n'))
    }
    val CUTOUTS = listOf("auto", "clear", "ignore")

    /** Is the camera's hole kept clear, sideways or upright? */
    fun clearOfCutout(choice: String, sideways: Boolean): Boolean = when (choice) {
        "clear" -> true
        "ignore" -> false
        else -> !sideways
    }

    /**
     * The colour matrix (Android's 4×5, offsets in 0..255) that turns the black design into [theme], or null for black.
     * The negative turns the lightness over and keeps every
     * colour's hue and chroma: c' = c + (a − (1 + b)·Y), Y the luminance (Rec. 709) — black becomes a soft white (a = 0.95),
     * white a near black (0.95 − 0.88 = 0.07); a red stays a red, a green meter a green, darker on the light ground.
     */
    fun matrixOf(theme: String): FloatArray? = when (themeOf(theme)) {
        "negative" -> {
            val a = 0.95f; val b = 0.88f
            val w = floatArrayOf(0.2126f, 0.7152f, 0.0722f)
            val m = FloatArray(20)
            for (r in 0 until 3) {
                for (c in 0 until 3) m[r * 5 + c] = (if (r == c) 1f else 0f) - (1f + b) * w[c]
                m[r * 5 + 4] = a * 255f
            }
            m[18] = 1f
            m
        }
        // 1.5.6: where the window cannot run a shader (before Android 13), a tone's nearest matrix: its ground at black,
        // its words at white, every colour carried on the way (c' = ground + (ink − ground)·Y + tint·(c − Y))
        in TONES.keys -> {
            val t = TONES.getValue(themeOf(theme))
            val w = floatArrayOf(0.2126f, 0.7152f, 0.0722f)
            val m = FloatArray(20)
            for (r in 0 until 3) {
                val bg = ch(t.cols[0], r); val ink = ch(t.cols.last(), r)
                for (c in 0 until 3) m[r * 5 + c] = (ink - bg - t.tint) * w[c] + (if (r == c) t.tint else 0f)
                m[r * 5 + 4] = bg * 255f
            }
            m[18] = 1f
            m
        }
        else -> null
    }

    /** [rgb] (0..1 each) through [m] (as Android applies it, clamped). */
    fun apply(m: FloatArray, rgb: FloatArray): FloatArray = FloatArray(3) { r ->
        (m[r * 5] * rgb[0] + m[r * 5 + 1] * rgb[1] + m[r * 5 + 2] * rgb[2] + m[r * 5 + 4] / 255f).coerceIn(0f, 1f)
    }

    /**
     * The colour to draw so that, through [theme]'s matrix, [rgb] (0..1 each) comes out as it is — for the identity colours
     * (the titles' letters, the studios' marks), which must not turn pastel on the light ground. Exact where the result stays
     * within 0..1; a clamped colour comes out close to itself (never the pastel the bare matrix makes of a dark one).
     */
    fun keep(theme: String, rgb: FloatArray): FloatArray = when (themeOf(theme)) {
        "negative" -> {
            val y = 0.2126f * rgb[0] + 0.7152f * rgb[1] + 0.0722f * rgb[2]
            val k = (0.95f - 1.88f * y) / 0.88f
            FloatArray(3) { (rgb[it] + k).coerceIn(0f, 1f) }
        }
        else -> rgb
    }
}
