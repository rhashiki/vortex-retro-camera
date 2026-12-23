package com.vortex.retrocamera.film

import kotlin.math.roundToInt

/** Long and short edges are independent of device rotation. */
enum class CameraBody(val label: String, val short: Int, val long: Int, val hint: String) {
    CLASSIC("VX-1", 3, 4, "Clássica · quadro padrão do sensor"),
    STREET("Rua 35", 2, 3, "Fotografia de rua · proporção de 35 mm"),
    SQUARE("Quadra", 1, 1, "Quadrada · composição central"),
    WIDE("Scope", 9, 16, "Panorâmica · retrato vertical ou paisagem ampla");

    fun aspect(landscape: Boolean): Float =
        if (landscape) long.toFloat() / short else short.toFloat() / long

    fun ratio(landscape: Boolean) = if (landscape) "$long:$short" else "$short:$long"

    /** A centered crop never enlarges the source or stretches its pixels. */
    fun crop(w: Int, h: Int): Gate {
        require(w > 0 && h > 0)
        val aspect = aspect(w > h)
        val width = (h * aspect).roundToInt().coerceIn(1, w)
        val height = (w / aspect).roundToInt().coerceIn(1, h)
        return Gate((w - width) / 2, (h - height) / 2, width, height)
    }
}

data class Gate(val left: Int, val top: Int, val width: Int, val height: Int)

/** Software optics. Zoom is controlled separately by CameraX. */
enum class LensProfile(val label: String, val hint: String) {
    CLEAR("Cristal", "Cores do filme, sem ajuste adicional"),
    HALO("Bruma", "Menos contraste, altas luzes peroladas"),
    SOLAR("Solar", "Vidro quente, sombras âmbar e vinheta"),
    POLAR("Polar", "Contraste firme, tons frios e azuis profundos");

    fun applyTo(film: FilmPreset): FilmPreset {
        if (this == CLEAR) return film
        // ORIGINAL bypasses film toning unless an optic has been added to it.
        val base = if (film.name == "ORIGINAL") film.copy(name = label) else film
        return when (this) {
            CLEAR -> film
            HALO -> base.copy(contrast = base.contrast * .85f, lift = base.lift + .037f,
                saturation = base.saturation * .88f, fadedBlacks = base.fadedBlacks + .045f,
                highlightTintB = base.highlightTintB + if (base.monochrome) 0f else .032f)
            SOLAR -> base.copy(red = base.red * 1.095f, blue = base.blue * .89f,
                lift = base.lift + .019f, vignette = base.vignette + .22f,
                shadowTintR = base.shadowTintR + if (base.monochrome) 0f else .039f)
            POLAR -> base.copy(red = base.red * .90f, green = base.green * 1.02f,
                blue = base.blue * 1.095f, contrast = base.contrast * 1.14f,
                vignette = base.vignette + .10f, saturation = base.saturation * 1.09f)
        }
    }
}

data class CameraKit(
    val body: CameraBody = CameraBody.CLASSIC,
    val lens: LensProfile = LensProfile.CLEAR,
    val film: String = FilmCatalog.presets.first().name
) {
    val index: Int get() = FilmCatalog.presets.indexOfFirst { it.name == film }.coerceAtLeast(0)
    val label: String get() = listOf(body.label, lens.label, FilmCatalog.presets[index].name).joinToString("  ·  ")
    fun encode() = listOf(body.name, lens.name, film).joinToString("|")

    companion object {
        fun decode(raw: String?): CameraKit? {
            val fields = raw?.split('|') ?: return null
            if (fields.size != 3 || FilmCatalog.presets.none { it.name == fields[2] }) return null
            return CameraKit(
                CameraBody.entries.find { it.name == fields[0] } ?: return null,
                LensProfile.entries.find { it.name == fields[1] } ?: return null,
                fields[2]
            )
        }
    }
}

/** Exposures are grouped for display only. A full roll never blocks the camera. */
data class FilmCounter(val total: Int) {
    val roll get() = total.coerceAtLeast(0) / 36 + 1
    val exposed get() = total.coerceAtLeast(0) % 36
    val remaining get() = 36 - exposed
}

fun orderedFilms(favorites: Set<String>): List<Int> =
    FilmCatalog.presets.indices.sortedByDescending { FilmCatalog.presets[it].name in favorites }
