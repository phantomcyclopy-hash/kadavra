package com.kadrava.audio.param

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.round

/**
 * How a control's travel maps onto the value. BIPOLAR_LOG is for a range symmetric around 0 (a speed of −16…+16): logarithmic
 * on each side of the centre, so small values get as much travel as large ones; [ParamSpec.curve] sets how strongly.
 */
enum class Scale { LINEAR, LOG, BIPOLAR_LOG }

/**
 * One parameter of a module, described once (parameter model, F2.2): a stable [id] ("heisenberg.delayMs": module, then the
 * field name in the module's parameter class, the same name sessions are saved with), the control's [label], range, [default],
 * [scale] and [resolution], and how the value reads ([format]). Panels, presets and, later, automation and modulation all
 * work through it, so a control is no longer just its label.
 * Values are doubles; a toggle is 0/1 and a choice is the index into [choices].
 * [offValue] is an end of the range that means "off" (a low-pass at 20 kHz): it reads [offText], and a drag within 1 % of
 * that end lands exactly on it. [inverted] puts the maximum at the left end of the control.
 * The control may cover less than the valid range ([sliderMin]..[sliderMax], e.g. 1–16 grains of a valid 1–64): typing still
 * reaches the whole range. [display] scales the value for reading and typing (100 shows 0.25 as 25 %).
 */
class ParamSpec(
    val id: String,
    val label: String,
    val min: Double,
    val max: Double,
    val default: Double,
    val scale: Scale = Scale.LINEAR,
    /** Steps per unit when the control is dragged (10 = 0.1 steps, 1 = integers); 0 = continuous. */
    val resolution: Double = 0.0,
    /** java.util.Formatter pattern for the value, e.g. "%.0f ms". */
    val format: String = "%.2f",
    val choices: List<String>? = null,
    val offValue: Double? = null,
    val offText: String = "off",
    /** How close to [offValue] still reads as off (values coming from older sessions or typing). */
    val offTolerance: Double = 0.0,
    val inverted: Boolean = false,
    val toggle: Boolean = false,
    val sliderMin: Double = min,
    val sliderMax: Double = max,
    val display: Double = 1.0,
    /** Strength of the BIPOLAR_LOG curve. */
    val curve: Double = 10.0,
) {
    init {
        require(id.matches(Regex("[a-z][a-zA-Z0-9]*(\\.[a-zA-Z][a-zA-Z0-9]*)+"))) { "bad parameter id '$id'" }
        require(min.isFinite() && max.isFinite() && min < max) { "$id: range $min..$max" }
        require(default in min..max) { "$id: default $default outside $min..$max" }
        require(scale != Scale.LOG || min > 0) { "$id: a log scale needs a positive range" }
        require(sliderMin >= min && sliderMax <= max && sliderMin < sliderMax) { "$id: slider range $sliderMin..$sliderMax" }
        require(scale != Scale.LOG || sliderMin > 0) { "$id: a log scale needs a positive slider range" }
        require(scale != Scale.BIPOLAR_LOG || (sliderMin == -sliderMax && curve > 0)) { "$id: bipolar range must be symmetric" }
        require(offValue == null || offValue == sliderMin || offValue == sliderMax) { "$id: off must be an end of the slider" }
        require(display > 0)
        if (choices != null) require(min == 0.0 && max == choices.size - 1.0 && resolution == 1.0) { "$id: choice range" }
    }

    /** Module part of the [id]. */
    val module: String get() = id.substringBefore('.')
    /** Field part of the [id]. */
    val field: String get() = id.substringAfterLast('.')

    val isInteger: Boolean get() = resolution == 1.0

    fun clamp(v: Double): Double = if (v.isNaN()) default else v.coerceIn(min, max)

    /** Rounded to [resolution], then clamped. */
    fun quantize(v: Double): Double = clamp(if (resolution > 0) round(v * resolution) / resolution else v)

    /** A loaded value: clamped, and rounded when the parameter is a whole number. */
    fun typed(v: Double): Double = if (isInteger) round(clamp(v)) else clamp(v)

    /** A number typed on the panel, in display units (25 for 25 %). */
    fun fromTyped(t: Double): Double = typed(t / display)

    /**
     * 0.48.0 (F9.8): where a double tap on the control puts it — the default's position — or null when the default lies
     * outside what the control can show (it could not be reached by it).
     */
    fun resetFraction(): Float? {
        val f = toFraction(default)
        val back = fromFraction(f)
        val tol = maxOf(1e-9, abs(sliderMax - sliderMin) * 1e-6, if (isInteger) 0.5 else 0.0)
        return if (abs(back - default) <= tol) f.toFloat() else null
    }

    /** Position of [v] on the control, 0..1. */
    fun toFraction(v: Double): Double {
        val c = clamp(v).coerceIn(sliderMin, sliderMax)
        val f = when (scale) {
            Scale.LINEAR -> (c - sliderMin) / (sliderMax - sliderMin)
            Scale.LOG -> ln(c / sliderMin) / ln(sliderMax / sliderMin)
            Scale.BIPOLAR_LOG -> 0.5 + 0.5 * kotlin.math.sign(c) * ln(1 + abs(c) * curve) / ln(1 + sliderMax * curve)
        }
        return (if (inverted) 1 - f else f).coerceIn(0.0, 1.0)
    }

    /** Value at control position [fraction] (0..1), quantised; snaps onto [offValue] near its end. */
    fun fromFraction(fraction: Double): Double {
        val f0 = fraction.coerceIn(0.0, 1.0)
        val f = if (inverted) 1 - f0 else f0
        val off = offValue
        if (off != null) {
            val offEnd = if (off == sliderMin) 0.0 else 1.0
            if (abs(f - offEnd) <= SNAP) return off
        }
        val v = when (scale) {
            Scale.LINEAR -> sliderMin + f * (sliderMax - sliderMin)
            Scale.LOG -> sliderMin * exp(f * ln(sliderMax / sliderMin))
            Scale.BIPOLAR_LOG -> {
                val u = 2 * f - 1
                kotlin.math.sign(u) * (exp(abs(u) * ln(1 + sliderMax * curve)) - 1) / curve
            }
        }
        return quantize(v)
    }

    fun isOff(v: Double): Boolean = offValue != null && abs(v - offValue) <= offTolerance

    /** The value as the panel shows it. */
    fun format(v: Double): String = when {
        choices != null -> choices[clamp(v).toInt()]
        toggle -> if (v >= 0.5) "on" else "off"
        isOff(v) -> offText
        else -> format.format(v * display)
    }

    override fun toString(): String = id

    companion object {
        const val SNAP = 0.01

        fun toggle(id: String, label: String, default: Boolean) =
            ParamSpec(id, label, 0.0, 1.0, if (default) 1.0 else 0.0, resolution = 1.0, toggle = true)

        fun choice(id: String, label: String, choices: List<String>, default: Int) =
            ParamSpec(id, label, 0.0, choices.size - 1.0, default.toDouble(), resolution = 1.0, choices = choices)
    }
}

/** Ties a [spec] to one field of a module's parameter class [P]. */
class ParamBinding<P>(val spec: ParamSpec, val get: (P) -> Double, val set: (P, Double) -> P)

/**
 * Every parameter of one module, in panel order. Gives the values by id (a preset) and applies them back: unknown ids are
 * ignored, values are clamped, missing ones keep what [P] had.
 */
class ModuleParams<P>(val module: String, val bindings: List<ParamBinding<P>>) {
    init {
        require(bindings.all { it.spec.module == module }) { "$module: parameter of another module" }
        require(bindings.map { it.spec.id }.toSet().size == bindings.size) { "$module: duplicate parameter id" }
    }

    val specs: List<ParamSpec> get() = bindings.map { it.spec }

    operator fun get(id: String): ParamSpec? = bindings.firstOrNull { it.spec.id == id }?.spec

    fun values(p: P): Map<String, Double> = bindings.associate { it.spec.id to it.get(p) }

    fun apply(p: P, values: Map<String, Double>): P {
        var r = p
        for (b in bindings) {
            val v = values[b.spec.id] ?: continue
            r = b.set(r, b.spec.typed(v))
        }
        return r
    }

    fun defaults(p: P): P = apply(p, bindings.associate { it.spec.id to it.spec.default })
}
