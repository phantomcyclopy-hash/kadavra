package com.kadavra.project

import com.kadavra.cindy.InstrumentModel

/**
 * 0.92.0: **Sapphire's projects** — folders on the phone, in the user's Kadavra folder under [SampleBanks.PROJECTS_DIR]:
 * - [SONG]: the song (its instrument model, as the session keeps it) and its name;
 * - `samples/`, `soundfonts/`: the files the song plays, copied beside it, so the folder holds the whole project;
 * - [META]: its colour (hidden).
 * The folder's name is the project's: renaming the project renames the folder. Kadavra and Lambda keep no projects; they
 * send their sound to Sapphire, or to a sample bank.
 */
object SapphireProjects {
    const val SONG = "song.json"
    const val META = ".kadavra-project.json"
    const val SAMPLES = "samples"
    const val SOUNDFONTS = "soundfonts"
    const val FORMAT = "kadavra-sapphire-project"
    const val VERSION = 1

    /** A project: its folder's document id, name and colour. */
    data class Project(val id: String, val name: String, val color: Int)

    /** The song file's text for [model] named [name]. */
    fun encode(name: String, model: InstrumentModel): String =
        Json.write(linkedMapOf("format" to FORMAT, "version" to VERSION, "name" to name, "instrument" to ParamCodec().encode(model)))

    /** The name and model in a song file's [text]; throws when it is not one. */
    fun decode(text: String): Pair<String, InstrumentModel> {
        val doc = Json.parse(text) as? Map<*, *> ?: throw Json.ParseException("not an object")
        if (doc["format"] != FORMAT) throw Json.ParseException("not a Sapphire project")
        val v = (doc["version"] as? Number)?.toInt() ?: throw Json.ParseException("no version")
        if (v > VERSION) throw Json.ParseException("made by a newer Kadavra")
        val model = ParamCodec().decode(doc["instrument"], InstrumentModel::class.java, InstrumentModel())
        return (doc["name"] as? String ?: "Project") to model
    }

    /** The file names of [names] that the song file's [text] refers to (as whole strings). */
    fun referenced(text: String, names: Collection<String>): List<String> = names.filter { asValue(it).containsMatchIn(text) }

    /**
     * 1.16.1: [name] as a string value in the JSON, never as a key (a key is followed by ':') — a file called like a field
     * ("take", "seed") is neither found nor renamed where the field's name stands.
     */
    private fun asValue(name: String) = Regex(Regex.escape(Json.write(name)) + "(?!\\s*:)")

    /** [model] with its references to files renamed by [map] (old name → new name). */
    fun remap(model: InstrumentModel, map: Map<String, String>): InstrumentModel {
        if (map.isEmpty()) return model
        var t = Json.write(ParamCodec().encode(model))
        for ((a, b) in map) t = asValue(a).replace(t, Regex.escapeReplacement(Json.write(b)))
        return ParamCodec().decode(Json.parse(t), InstrumentModel::class.java, model)
    }
}
