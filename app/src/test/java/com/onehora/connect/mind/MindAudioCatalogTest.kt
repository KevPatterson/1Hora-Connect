package com.onehora.connect.mind

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sqrt

class MindAudioCatalogTest {
    @Test
    fun everyActivityBelongsToASelectableMode() {
        MindMode.values().forEach { mode ->
            assertTrue(MindActivity.values().any { it.mode == mode })
        }
    }

    @Test
    fun focusAndSleepOfferDistinctActivities() {
        assertEquals(4, MindActivity.values().count { it.mode == MindMode.FOCUS })
        assertEquals(3, MindActivity.values().count { it.mode == MindMode.SLEEP })
    }

    @Test
    fun attentionModulationIsAnOptionalMode() {
        assertEquals(2, MindActivity.values().count { it.mode == MindMode.ADHD_FOCUS })
    }

    @Test
    fun allSevenNoiseColorsAreSelectable() {
        assertEquals(
            setOf("WHITE", "PINK", "BROWN", "BLUE", "VIOLET", "GRAY", "GREEN"),
            NoiseColor.values().map { it.name }.toSet()
        )
        NoiseColor.values().forEach { color ->
            assertTrue(color.title.isNotBlank())
            assertTrue(color.spectrum.isNotBlank())
            assertTrue(color.sound.isNotBlank())
            assertTrue(color.evidence.isNotBlank())
        }
    }

    @Test
    fun eachNoiseGeneratorProducesFiniteBoundedNonSilentAudio() {
        NoiseColor.values().forEach { color ->
            val generator = ColoredNoiseGenerator(color, sampleRate = 48_000, seed = 1234567)
            var sumSquares = 0.0
            var peak = 0.0
            repeat(48_000) {
                val sample = generator.nextSample().toDouble()
                assertTrue("Non-finite sample in $color", sample.isFinite())
                assertTrue("Out-of-range sample in $color", sample in -0.900001..0.900001)
                sumSquares += sample * sample
                peak = maxOf(peak, kotlin.math.abs(sample))
            }
            val rms = sqrt(sumSquares / 48_000.0)
            assertTrue("$color should not be silent (RMS=$rms)", rms > 0.02)
            assertTrue("$color should remain below the configured peak (RMS=$rms)", rms < 0.50)
            assertTrue("$color should have non-zero peaks", peak > 0.05)
        }
    }

    @Test
    fun generatorsAreDeterministicForASeed() {
        NoiseColor.values().forEach { color ->
            val first = ColoredNoiseGenerator(color, seed = 42)
            val second = ColoredNoiseGenerator(color, seed = 42)
            repeat(4_096) {
                assertEquals(first.nextSample(), second.nextSample(), 0.000001f)
            }
        }
    }
}
