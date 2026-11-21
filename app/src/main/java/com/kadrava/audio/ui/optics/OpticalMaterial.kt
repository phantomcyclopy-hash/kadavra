package com.kadrava.audio.ui.optics

/**
 * Every number that decides how one kind of glass surface looks, in one place. A surface (panel, key, slider bead) is
 * rendered from one of these; nothing else in the optical code has a magic constant for strength or size.
 *
 * All strengths are 0..1 multipliers of the layer they name. They are a visual approximation, not measured optics.
 */
data class OpticalMaterial(
    /** Width of the curved edge zone (the "bevel") in dp: where Fresnel reflection and the film colours live. */
    val bevelDp: Float,
    /** Schlick reflectance at normal incidence: how reflective the flat centre is (glass is about 0.04). */
    val f0: Float,
    /** Strength of the Fresnel edge reflection. */
    val fresnel: Float,
    /** Centre of the film thickness window, in nm (see [ThinFilm]); with [filmSpanNm] it picks which colours appear. */
    val filmCenterNm: Float,
    val filmSpanNm: Float,
    /** Visibility of the interference colours at rest, and the extra visibility when the light is near. */
    val filmBase: Float,
    val filmBoost: Float,
    /** Primary specular line, soft secondary reflection, internal reflection (bottom), concentrated light spots. */
    val specular: Float,
    val diffuse: Float,
    val internal: Float,
    val hotspot: Float,
    /** Cool/warm separation along the brightest edge. */
    val dispersion: Float,
    /** Optical depth: the faint caustic and inner bounce under the glass. */
    val depth: Float,
    /** How much the shared light influences this material (0 = lit only by the fixed key light). */
    val lightInfluence: Float,
    /** How much touch and the active state brighten the optical layers. */
    val interaction: Float,
    /** 2 = every layer (panels, primary actions); 1 = the cheap set for the many small keys. */
    val detail: Int,
)

object OpticalMaterials {
    /** Neutral panels: a quiet Fresnel rim and slow, localized white reflections; no visible thin-film colour. */
    val Panel = OpticalMaterial(
        bevelDp = 4f, f0 = 0.04f, fresnel = 0.34f,
        filmCenterNm = 378f, filmSpanNm = 52f, filmBase = 0f, filmBoost = 0f,
        specular = 0.46f, diffuse = 0.12f, internal = 0.08f, hotspot = 0.16f, dispersion = 0f, depth = 0.10f,
        lightInfluence = 1f, interaction = 0.30f, detail = 2,
    )

    /** Secondary keys: the cheap layers; the optics show mostly when touched or active. */
    val Key = OpticalMaterial(
        bevelDp = 3.5f, f0 = 0.04f, fresnel = 0.42f,
        filmCenterNm = 378f, filmSpanNm = 52f, filmBase = 0.12f, filmBoost = 0.40f,
        specular = 0.50f, diffuse = 0f, internal = 0f, hotspot = 0f, dispersion = 0f, depth = 0f,
        lightInfluence = 1f, interaction = 1.0f, detail = 1,
    )

    /** Primary actions (Play, Process, Cancel): all layers and more reflection. */
    val KeyPrimary = Key.copy(
        fresnel = 0.62f, filmBase = 0.22f, filmBoost = 0.55f, specular = 0.75f, diffuse = 0.22f,
        internal = 0.20f, hotspot = 0.38f, dispersion = 0.42f, depth = 0.40f, detail = 2,
    )

    /** The slider bead: a small piece of polished glass, always visibly lit. */
    val Bead = OpticalMaterial(
        bevelDp = 3f, f0 = 0.05f, fresnel = 0.70f,
        filmCenterNm = 378f, filmSpanNm = 52f, filmBase = 0.30f, filmBoost = 0.45f,
        specular = 0.90f, diffuse = 0.30f, internal = 0.28f, hotspot = 0f, dispersion = 0.50f, depth = 0f,
        lightInfluence = 1f, interaction = 0.6f, detail = 2,
    )
}
