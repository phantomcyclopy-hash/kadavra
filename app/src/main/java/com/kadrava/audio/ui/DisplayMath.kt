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
    val THEMES = listOf("black", "grey", "light")
    val CUTOUTS = listOf("auto", "clear", "ignore")

    /** Is the camera's hole kept clear, sideways or upright? */
    fun clearOfCutout(choice: String, sideways: Boolean): Boolean = when (choice) {
        "clear" -> true
        "ignore" -> false
        else -> !sideways
    }

    /**
     * The colour matrix (Android's 4×5, offsets in 0..255) that turns the black design into [theme], or null for black.
     * Grey lifts the blacks to a dark grey (#1F1F1F) keeping the whites. Light turns the lightness over and keeps every
     * colour's hue and chroma: c' = c + (a − (1 + b)·Y), Y the luminance (Rec. 709) — black becomes a soft white (a = 0.95),
     * white a near black (0.95 − 0.88 = 0.07); a red stays a red, a green meter a green, darker on the light ground.
     */
    fun matrixOf(theme: String): FloatArray? = when (theme) {
        "grey" -> {
            val g = 0.12f; val k = 1f - g
            floatArrayOf(k, 0f, 0f, 0f, g * 255f, 0f, k, 0f, 0f, g * 255f, 0f, 0f, k, 0f, g * 255f, 0f, 0f, 0f, 1f, 0f)
        }
        "light" -> {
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
    fun keep(theme: String, rgb: FloatArray): FloatArray = when (theme) {
        "grey" -> FloatArray(3) { ((rgb[it] - 0.12f) / 0.88f).coerceIn(0f, 1f) }
        "light" -> {
            val y = 0.2126f * rgb[0] + 0.7152f * rgb[1] + 0.0722f * rgb[2]
            val k = (0.95f - 1.88f * y) / 0.88f
            FloatArray(3) { (rgb[it] + k).coerceIn(0f, 1f) }
        }
        else -> rgb
    }
}
