package com.vortex.retrocamera.film

import org.junit.Assert.*
import org.junit.Test

class CameraKitTest {
    @Test fun centeredGatesWorkInBothOrientations() {
        assertEquals(Gate(0, 0, 3000, 4000), CameraBody.CLASSIC.crop(3000, 4000))
        assertEquals(Gate(0, 500, 3000, 3000), CameraBody.SQUARE.crop(3000, 4000))
        assertEquals(Gate(500, 0, 3000, 3000), CameraBody.SQUARE.crop(4000, 3000))
        assertEquals(Gate(0, 375, 4000, 2250), CameraBody.WIDE.crop(4000, 3000))
        assertEquals(Gate(100, 0, 1600, 2400), CameraBody.STREET.crop(1800, 2400))
        for (body in CameraBody.entries) {
            for (w in listOf(1, 65, 1000, 4095)) for (h in listOf(1, 80, 655, 4000)) {
                val gate = body.crop(w, h)
                assertTrue(gate.left >= 0 && gate.top >= 0)
                assertTrue(gate.width in 1..w && gate.height in 1..h)
                assertTrue(gate.left + gate.width <= w && gate.top + gate.height <= h)
            }
        }
    }

    @Test fun allSelectionsRoundTripByName() {
        for (body in CameraBody.entries) for (lens in LensProfile.entries) {
            for (film in FilmCatalog.presets) {
                val kit = CameraKit(body, lens, film.name)
                assertEquals(kit, CameraKit.decode(kit.encode()))
                assertEquals(film, FilmCatalog.presets[kit.index])
            }
        }
        assertNull(CameraKit.decode(null))
        assertNull(CameraKit.decode("SQUARE|SOLAR|invalid"))
        assertNull(CameraKit.decode("legacy"))
    }

    @Test fun eachLensChangesTheBaseWithoutModifyingItsData() {
        val source = FilmCatalog.presets.first()
        assertSame(source, LensProfile.CLEAR.applyTo(source))
        assertEquals(4, LensProfile.entries.map { it.applyTo(source).red to it.applyTo(source).contrast }.distinct().size)
        assertEquals("ORIGINAL", source.name)
    }

    @Test fun favoritesAreFirstWhileIndicesAndRelativeOrderArePreserved() {
        val presets = FilmCatalog.presets
        val order = orderedFilms(setOf(presets[4].name, presets[2].name))
        assertEquals(listOf(2, 4, 0, 1, 3), order.take(5))
        assertEquals(presets.indices.toList(), order.sorted())
    }

    @Test fun counterShowsAvailableFramesAndReloadsAtThirtySix() {
        assertEquals(36, FilmCounter(0).remaining)
        assertEquals(35, FilmCounter(1).remaining)
        assertEquals(1, FilmCounter(35).remaining)
        assertEquals(36, FilmCounter(36).remaining)
        assertEquals(35, FilmCounter(73).remaining)
    }

    @Test fun rollAdvancesAfterSavingTheLastFrame() {
        assertEquals(1, FilmCounter(35).roll)
        assertEquals(35, FilmCounter(35).exposed)
        assertEquals(2, FilmCounter(36).roll)
        assertEquals(0, FilmCounter(36).exposed)
        assertEquals(1, FilmCounter(73).exposed)
    }
}
