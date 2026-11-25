package com.kadrava.audio.param

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.round

/** How a control's travel maps onto the value. */
enum class Scale { LINEAR, LOG }

/**
 * One parameter of a module, described once (parameter model, F2.2): a stable [id] ("heisenberg.delayMs": module, then the
 * field name in the module's parameter class, the same name sessions are saved with), the control's [label], range, [default],
 * [scale] and [resolution], and how the value reads ([format]). Panels, presets and, later, automation and modulation all
 * work through it, so a control is no longer just its label.
 * Values are doubles; a toggle is 0/1 and a choice is the index into [choices].
 * [offValue] is an end of the range that means "off" (a low-pass at 20 kHz): it reads [offText], and a drag within 1 % of
 * that end lands exactly on it. [inverted] puts the maximum at the left end of the control.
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
) {
    init {
        require(id.matches(Regex("[a-z][a-zA-Z0-9]*(\\.[a-zA-Z][a-zA-Z0-9]*)+"))) { "bad parameter id '$id'" }
        require(min.isFinite() && max.isFinite() && min < max) { "$id: range $min..$max" }
        require(default in min..max) { "$id: default $default outside $min..$max" }
        require(scale != Scale.LOG || min > 0) { "$id: a log scale needs a positive range" }
        require(offValue == null || offValue == min || offValue == max) { "$id: off must be an end of the range" }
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

    /** A typed or loaded value: clamped, and rounded when the parameter is a whole number. */
    fun typed(v: Double): Double = if (isInteger) round(clamp(v)) else clamp(v)

    /** Position of [v] on the control, 0..1. */
    fun toFraction(v: Double): Double {
        val c = clamp(v)
        val f = when (scale) {
            Scale.LINEAR -> (c - min) / (max - min)
            Scale.LOG -> ln(c / min) / ln(max / min)
        }
        return (if (inverted) 1 - f else f).coerceIn(0.0, 1.0)
    }

    /** Value at control position [fraction] (0..1), quantised; snaps onto [offValue] near its end. */
    fun fromFraction(fraction: Double): Double {
        val f0 = fraction.coerceIn(0.0, 1.0)
        val f = if (inverted) 1 - f0 else f0
        val off = offValue
        if (off != null) {
            val offEnd = if (off == min) 0.0 else 1.0
            if (abs(f - offEnd) <= SNAP) return off
        }
        val v = when (scale) {
            Scale.LINEAR -> min + f * (max - min)
            Scale.LOG -> min * exp(f * ln(max / min))
        }
        return quantize(v)
    }

    fun isOff(v: Double): Boolean = offValue != null && abs(v - offValue) <= offTolerance

    /** The value as the panel shows it. */
    fun format(v: Double): String = when {
        choices != null -> choices[clamp(v).toInt()]
        toggle -> if (v >= 0.5) "on" else "off"
        isOff(v) -> offText
        else -> format.format(v)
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
