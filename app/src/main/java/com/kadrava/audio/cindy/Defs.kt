package com.kadrava.audio.cindy

import com.kadrava.audio.param.ParamSpec
import com.kadrava.audio.param.Scale

/** The signal types of section 6.1 of the plan. [ANY] is an output that takes the type of whatever it feeds. */
enum class Sig(val label: String) { AUDIO("audio"), CONTROL("control"), GATE("gate"), PITCH("pitch"), ANY("any") }

/** A jack. An input with [any] accepts every type (mixers, VCAs, utilities). */
class Port(val id: String, val label: String, val type: Sig, val any: Boolean = false)

/** How a module stands toward the voices: the voice input (one per voice), a boundary that sums voices, or ordinary. */
enum class Role { NORMAL, VOICE_IN, SUM, OUTPUT }

/**
 * One kind of module: its jacks, its parameters (the same [ParamSpec] model as the panels: id `cindy.<kind>.<field>`),
 * a cost class (1 cheap … 4 heavy, for the patch's estimate), and a factory for running instances.
 */
class ModuleDef(
    val kind: String, val label: String, val group: String,
    val inputs: List<Port>, val outputs: List<Port>, val params: List<ParamSpec>,
    val cost: Int, val role: Role = Role.NORMAL, val create: () -> CModule,
) {
    fun input(id: String): Port? = inputs.firstOrNull { it.id == id }
    fun output(id: String): Port? = outputs.firstOrNull { it.id == id }
    fun param(field: String): ParamSpec? = params.firstOrNull { it.field == field }
    fun paramIndex(field: String): Int = params.indexOfFirst { it.field == field }
}

/** Shorthands for module definitions. */
internal fun pa(kind: String, field: String, label: String, min: Double, max: Double, def: Double, scale: Scale = Scale.LINEAR, res: Double = 0.0, fmt: String = "%.2f") =
    ParamSpec("cindy.$kind.$field", label, min, max, def, scale, res, fmt)
internal fun pc(kind: String, field: String, label: String, choices: List<String>, def: Int) = ParamSpec.choice("cindy.$kind.$field", label, choices, def)
internal fun pt(kind: String, field: String, label: String, def: Boolean) = ParamSpec.toggle("cindy.$kind.$field", label, def)
internal fun inA(id: String, label: String = id.uppercase()) = Port(id, label, Sig.AUDIO)
internal fun inC(id: String, label: String = id.uppercase()) = Port(id, label, Sig.CONTROL)
internal fun inG(id: String, label: String = id.uppercase()) = Port(id, label, Sig.GATE)
internal fun inP(id: String, label: String = id.uppercase()) = Port(id, label, Sig.PITCH)
internal fun inAny(id: String, label: String = id.uppercase()) = Port(id, label, Sig.AUDIO, any = true)
internal fun outA(id: String, label: String = id.uppercase()) = Port(id, label, Sig.AUDIO)
internal fun outC(id: String, label: String = id.uppercase()) = Port(id, label, Sig.CONTROL)
internal fun outG(id: String, label: String = id.uppercase()) = Port(id, label, Sig.GATE)
internal fun outP(id: String, label: String = id.uppercase()) = Port(id, label, Sig.PITCH)
internal fun outAny(id: String, label: String = id.uppercase()) = Port(id, label, Sig.ANY)

/** Clock divisions in beats (the session's beat unit). */
internal val DIVISIONS = listOf("4 bars", "2 bars", "1 bar", "1/2", "1/4", "1/8", "1/16", "1/32", "1/4T", "1/8T", "1/16T")
internal fun divisionBeats(i: Int, beatsPerBar: Int = 4): Double = when (i) {
    0 -> 4.0 * beatsPerBar; 1 -> 2.0 * beatsPerBar; 2 -> beatsPerBar.toDouble(); 3 -> 2.0; 4 -> 1.0; 5 -> 0.5; 6 -> 0.25; 7 -> 0.125
    8 -> 2.0 / 3; 9 -> 1.0 / 3; else -> 1.0 / 6
}
internal val RUN_MODES = listOf("auto", "transport", "free")

/** Every module of the 1.0 library (section 6.3), in the order the rack's Add list shows them. */
object CindyModules {
    val all: List<ModuleDef> by lazy {
        listOf(
            KEYS_DEF, VCO_DEF, NOISE_DEF, SVF_DEF, LADDER_DEF, ADSR_DEF, LFO_DEF, FOLLOWER_DEF, SH_DEF, SLEW_DEF, RANDOM_DEF,
            MIXER_DEF, VCA_DEF, ATTEN_DEF, OFFSET_DEF, MULT_DEF, INVERT_DEF, QUANT_DEF, GATETOOL_DEF, SUM_DEF, OUTPUT_DEF,
            CLOCK_DEF, CLOCKDIV_DEF, SEQ_DEF, EUCLID_DEF, ARP_DEF,
        )
    }
    private val byKind by lazy { all.associateBy { it.kind } }
    fun of(kind: String): ModuleDef? = byKind[kind]
    val groups: List<String> = listOf("Voice", "Sources", "Filters", "Modulation", "Utilities", "Sequencing")
}
