package com.onehora.connect.mind

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.sin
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
    fun adhdAttentionModeHasTwoTaskProfiles() {
        assertEquals(2, MindActivity.values().count { it.mode == MindMode.ADHD_FOCUS })
    }

    @Test
    fun sleepFadeOnlyAppliesToSleepAndReachesSilenceAtTheEnd() {
        assertEquals(1f, SleepFadeEnvelope.multiplier(MindMode.SLEEP, 60_001L), 0.0001f)
        assertEquals(0.5f, SleepFadeEnvelope.multiplier(MindMode.SLEEP, 30_000L), 0.0001f)
        assertEquals(0f, SleepFadeEnvelope.multiplier(MindMode.SLEEP, 0L), 0.0001f)
        assertEquals(1f, SleepFadeEnvelope.multiplier(MindMode.FOCUS, 30_000L), 0.0001f)
        assertEquals(1f, SleepFadeEnvelope.multiplier(MindMode.ADHD_FOCUS, 10_000L), 0.0001f)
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
            val generator = ColoredNoiseGenerator(color, sampleRate = SAMPLE_RATE, seed = 1234567)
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
            assertTrue("$color should remain below the configured RMS ceiling (RMS=$rms)", rms < 0.50)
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

    @Test
    fun classicNoiseColorsHaveTheirExpectedOctaveSlopes() {
        val expected = mapOf(
            NoiseColor.WHITE to 0.0,
            NoiseColor.PINK to -3.0,
            NoiseColor.BROWN to -6.0,
            NoiseColor.BLUE to 3.0,
            NoiseColor.VIOLET to 6.0
        )
        expected.forEach { (color, expectedSlope) ->
            val measured = octaveBandSlopeDb(ColoredNoiseGenerator(color, SAMPLE_RATE, 987654))
            measured.forEachIndexed { index, slope ->
                assertTrue(
                    "$color octave $index expected $expectedSlope dB, measured $slope dB",
                    kotlin.math.abs(slope - expectedSlope) <= 1.7
                )
            }
        }
    }

    @Test
    fun greenNoiseIsConcentratedAroundTheMiddleFrequencyBands() {
        val powers = octaveBandPowers(ColoredNoiseGenerator(NoiseColor.GREEN, SAMPLE_RATE, 246810))
        val lower = powers[0]
        val mid = (powers[1] + powers[2]) / 2.0
        val upper = powers[4]
        assertTrue("Green noise should emphasize its 500 Hz region", mid > lower)
        assertTrue("Green noise should suppress high-frequency energy", mid > upper * 3.0)
    }

    private fun octaveBandSlopeDb(generator: ColoredNoiseGenerator): List<Double> {
        val powers = octaveBandPowers(generator)
        return powers.zipWithNext { lower, upper -> 10.0 * log10(upper / lower) }
    }

    /**
     * Welch-style averaged periodogram; each octave is averaged per FFT bin so a flat
     * white-noise PSD measures approximately 0 dB/octave rather than +3 dB/octave.
     */
    private fun octaveBandPowers(generator: ColoredNoiseGenerator): List<Double> {
        val bands = listOf(
            125.0 to 250.0,
            250.0 to 500.0,
            500.0 to 1_000.0,
            1_000.0 to 2_000.0,
            2_000.0 to 4_000.0,
            4_000.0 to 8_000.0
        )
        val powerSums = DoubleArray(bands.size)
        val binCounts = IntArray(bands.size)
        repeat(BLOCKS) {
            val real = DoubleArray(FFT_SIZE)
            val imag = DoubleArray(FFT_SIZE)
            for (index in 0 until FFT_SIZE) {
                val window = 0.5 - 0.5 * cos(2.0 * PI * index / (FFT_SIZE - 1))
                real[index] = generator.nextSample().toDouble() * window
            }
            fft(real, imag)
            for (bin in 1 until FFT_SIZE / 2) {
                val frequency = bin.toDouble() * SAMPLE_RATE / FFT_SIZE
                val power = real[bin] * real[bin] + imag[bin] * imag[bin]
                bands.forEachIndexed { bandIndex, band ->
                    if (frequency >= band.first && frequency < band.second) {
                        powerSums[bandIndex] += power
                        binCounts[bandIndex]++
                    }
                }
            }
        }
        return powerSums.indices.map { index -> powerSums[index] / binCounts[index] }
    }

    private fun fft(real: DoubleArray, imag: DoubleArray) {
        val size = real.size
        var reversed = 0
        for (index in 1 until size) {
            var bit = size shr 1
            while ((reversed and bit) != 0) {
                reversed = reversed xor bit
                bit = bit shr 1
            }
            reversed = reversed xor bit
            if (index < reversed) {
                val realValue = real[index]
                real[index] = real[reversed]
                real[reversed] = realValue
                val imaginaryValue = imag[index]
                imag[index] = imag[reversed]
                imag[reversed] = imaginaryValue
            }
        }

        var length = 2
        while (length <= size) {
            val angle = -2.0 * PI / length
            val stepReal = cos(angle)
            val stepImaginary = sin(angle)
            var start = 0
            while (start < size) {
                var weightReal = 1.0
                var weightImaginary = 0.0
                for (offset in 0 until length / 2) {
                    val even = start + offset
                    val odd = even + length / 2
                    val oddReal = real[odd] * weightReal - imag[odd] * weightImaginary
                    val oddImaginary = real[odd] * weightImaginary + imag[odd] * weightReal
                    real[odd] = real[even] - oddReal
                    imag[odd] = imag[even] - oddImaginary
                    real[even] += oddReal
                    imag[even] += oddImaginary

                    val nextWeightReal = weightReal * stepReal - weightImaginary * stepImaginary
                    weightImaginary = weightReal * stepImaginary + weightImaginary * stepReal
                    weightReal = nextWeightReal
                }
                start += length
            }
            length = length shl 1
        }
    }

    companion object {
        private const val SAMPLE_RATE = 48_000
        private const val FFT_SIZE = 8_192
        private const val BLOCKS = 8
    }
}
