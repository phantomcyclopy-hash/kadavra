package com.kadavra.guide

/** 1.6.0: the words of the gear's About page — Kadavra's rights, and what it carries that others made. */
object About {
    /** The notice (the same words as the LICENSE file's copyright line). */
    const val RIGHTS = "© 2026 Numinal. All rights reserved."

    /** The fonts and sounds by others, each under its own licence (see third_party/ and LICENSE). */
    val CREDITS = listOf(
        "Inter and Fredoka fonts: SIL Open Font License 1.1.",
        "DejaVu Sans Mono font: Bitstream Vera licence.",
        "Piano: Salamander Grand Piano V3 by Alexander Holm, CC-BY 3.0.",
        "Orchestral and acoustic instruments: VSCO 2 Community Edition and VCSL by Versilian Studios, CC0 1.0.",
        "Each keeps its own licence.",
    )
}
