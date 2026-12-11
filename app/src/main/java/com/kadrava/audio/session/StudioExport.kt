package com.kadrava.audio.session

/** 0.95.0: what Kadavra's and Lambda's Export sends. */
enum class StudioExportWhat(val label: String) {
    AUDIO("This audio"), MIX("The mix (M)"), EVERY("Every audio"), RESULT("The result"), VIDEO("Video, this audio"), VIDEO_MIX("Video, the mix"),
    /** 0.97.0: Lambda's field as a video (its sound and its picture, made again from the Field's settings). */
    FIELD_VIDEO("Field video")
}

/** 0.95.0: where it goes. */
enum class StudioExportWhere(val label: String) { PHONE("The phone"), SAPPHIRE("Sapphire"), BANK("A sample bank") }

/** Where [w] can go: the phone always; Sapphire takes one audio; a bank takes an audio or the mix. */
fun StudioExportWhat.goes(where: StudioExportWhere): Boolean = when (where) {
    StudioExportWhere.PHONE -> true
    StudioExportWhere.SAPPHIRE -> this == StudioExportWhat.AUDIO
    StudioExportWhere.BANK -> this == StudioExportWhat.AUDIO || this == StudioExportWhat.MIX
}
