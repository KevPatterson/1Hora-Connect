package com.onehora.connect.mind

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

enum class NoiseColor(
    val title: String,
    val spectrum: String,
    val sound: String,
    val evidence: String
) {
    WHITE(
        "Blanco",
        "0 dB/oct · energía uniforme por Hz",
        "Siseo brillante, parecido a estática.",
        "En atención/TDAH es uno de los colores más estudiados. El beneficio combinado de blanco y rosa en tareas de laboratorio es pequeño y procede sobre todo de muestras jóvenes. Para dormir, los resultados del ruido blanco continuo son inconsistentes."
    ),
    PINK(
        "Rosa",
        "−3 dB/oct · potencia proporcional a 1/f",
        "Más cálido: recuerda a lluvia suave o viento.",
        "Hay evidencia de un efecto pequeño de ruido blanco/rosa en tareas de atención de jóvenes con TDAH o síntomas elevados. Existen estudios pequeños de ruido rosa y sueño, pero no prueban un beneficio específico en adultos con TDAH."
    ),
    BROWN(
        "Marrón / rojo",
        "−6 dB/oct · potencia proporcional a 1/f²",
        "Grave y profundo: retumbo o cascada lejana.",
        "Es una preferencia popular para dormir, pero la revisión de ruido en TDAH no encontró estudios de ruido marrón. Su eficacia específica para sueño o TDAH no está establecida."
    ),
    BLUE(
        "Azul",
        "+3 dB/oct · potencia creciente con frecuencia",
        "Más fino y agudo que el blanco.",
        "Definición espectral de ingeniería; no hay evidencia clínica sólida que lo recomiende para TDAH o sueño."
    ),
    VIOLET(
        "Violeta",
        "+6 dB/oct · potencia proporcional a f²",
        "Muy agudo y brillante; puede resultar estridente.",
        "Definición espectral de ingeniería; no hay evidencia clínica sólida que lo recomiende para TDAH o sueño. Empieza con volumen muy bajo."
    ),
    GRAY(
        "Gris",
        "Compensación perceptual aproximada",
        "Busca una sonoridad más equilibrada al oído.",
        "El ruido gris depende de la curva de ponderación utilizada. Esta versión es una aproximación tonal, no una calibración audiométrica ni una curva ISO certificada."
    ),
    GREEN(
        "Verde",
        "Banda media alrededor de 500 Hz",
        "Textura centrada en frecuencias medias.",
        "No tiene una definición espectral universal ni evidencia clínica específica para TDAH o sueño. Aquí se implementa como ruido de banda limitada en torno a 500 Hz."
    )
}

/**
 * Streaming colored-noise generator. The output is normalized conservatively but is not
 * calibrated in dB SPL: actual sound pressure depends on device, DAC, headphones and fit.
 */
internal class ColoredNoiseGenerator(
    private val color: NoiseColor,
    sampleRate: Int = 48_000,
    seed: Int = 0x13579BDF
) {
    private var randomState = if (seed == 0) 0x13579BDF else seed
    private var pink0 = 0.0
    private var pink1 = 0.0
    private var pink2 = 0.0
    private var pink3 = 0.0
    private var pink4 = 0.0
    private var pink5 = 0.0
    private var brown = 0.0
    private val blueFilter = FractionalDifferentiator(order = 0.5, taps = 96, gain = 0.28)
    private val violetFilter = FractionalDifferentiator(order = 1.0, taps = 2, gain = 0.22)

    private val greenFilter = Biquad.bandPass(sampleRate.toDouble(), 500.0, 0.9)
    private val grayLowShelf = Biquad.lowShelf(sampleRate.toDouble(), 160.0, 5.0)
    private val grayHighShelf = Biquad.highShelf(sampleRate.toDouble(), 6_000.0, 2.0)

    fun nextSample(): Float {
        val white = nextWhite()
        val raw = when (color) {
            NoiseColor.WHITE -> white * 0.26
            NoiseColor.PINK -> pink(white)
            NoiseColor.BROWN -> brown(white) * 0.62
            NoiseColor.BLUE -> blue(white) * 0.30
            NoiseColor.VIOLET -> violet(white) * 0.15
            NoiseColor.GRAY -> {
                val pink = pink(white)
                grayHighShelf.process(grayLowShelf.process(pink)) * 0.72
            }
            NoiseColor.GREEN -> greenFilter.process(white) * 1.35
        }
        return raw.coerceIn(-0.90, 0.90).toFloat()
    }

    private fun nextWhite(): Double {
        var x = randomState
        x = x xor (x shl 13)
        x = x xor (x ushr 17)
        x = x xor (x shl 5)
        randomState = x
        val unsigned = x.toLong() and 0xFFFF_FFFFL
        return (unsigned / 2_147_483_647.5) - 1.0
    }

    private fun pink(white: Double): Double {
        pink0 = 0.99886 * pink0 + white * 0.0555179
        pink1 = 0.99332 * pink1 + white * 0.0750759
        pink2 = 0.96900 * pink2 + white * 0.1538520
        pink3 = 0.86650 * pink3 + white * 0.3104856
        pink4 = 0.55000 * pink4 + white * 0.5329522
        pink5 = -0.7616 * pink5 - white * 0.0168980
        val pink = pink0 + pink1 + pink2 + pink3 + pink4 + pink5 + white * (0.115926 + 0.5362)
        return pink * 0.11
    }

    private fun brown(white: Double): Double {
        // Leaky integrator keeps the Brownian spectrum bounded in a finite audio stream.
        brown = 0.9980 * brown + white * 0.0200
        return brown
    }

    private fun blue(white: Double): Double = blueFilter.process(white)

    private fun violet(white: Double): Double = violetFilter.process(white)
}

/** RBJ cookbook filters used only for the documented green and approximate grey profiles. */
private class Biquad(
    private val b0: Double,
    private val b1: Double,
    private val b2: Double,
    private val a1: Double,
    private val a2: Double
) {
    private var x1 = 0.0
    private var x2 = 0.0
    private var y1 = 0.0
    private var y2 = 0.0

    fun process(input: Double): Double {
        val output = (b0 * input) + (b1 * x1) + (b2 * x2) - (a1 * y1) - (a2 * y2)
        x2 = x1
        x1 = input
        y2 = y1
        y1 = output
        return output
    }

    companion object {
        fun bandPass(sampleRate: Double, centerHz: Double, q: Double): Biquad {
            val omega = 2.0 * PI * centerHz / sampleRate
            val alpha = sin(omega) / (2.0 * q)
            val a0 = 1.0 + alpha
            return Biquad(
                b0 = alpha / a0,
                b1 = 0.0,
                b2 = -alpha / a0,
                a1 = (-2.0 * cos(omega)) / a0,
                a2 = (1.0 - alpha) / a0
            )
        }

        fun lowShelf(sampleRate: Double, frequency: Double, gainDb: Double): Biquad {
            val a = 10.0.pow(gainDb / 40.0)
            val omega = 2.0 * PI * frequency / sampleRate
            val c = cos(omega)
            val s = sin(omega)
            val alpha = s / 2.0 * sqrt(2.0) // shelf slope S=1
            val beta = 2.0 * sqrt(a) * alpha
            val a0 = (a + 1.0) + (a - 1.0) * c + beta
            val b0 = a * ((a + 1.0) - (a - 1.0) * c + beta)
            val b1 = 2.0 * a * ((a - 1.0) - (a + 1.0) * c)
            val b2 = a * ((a + 1.0) - (a - 1.0) * c - beta)
            val a1 = -2.0 * ((a - 1.0) + (a + 1.0) * c)
            val a2 = (a + 1.0) + (a - 1.0) * c - beta
            return Biquad(b0 / a0, b1 / a0, b2 / a0, a1 / a0, a2 / a0)
        }

        fun highShelf(sampleRate: Double, frequency: Double, gainDb: Double): Biquad {
            val a = 10.0.pow(gainDb / 40.0)
            val omega = 2.0 * PI * frequency / sampleRate
            val c = cos(omega)
            val s = sin(omega)
            val alpha = s / 2.0 * sqrt(2.0)
            val beta = 2.0 * sqrt(a) * alpha
            val a0 = (a + 1.0) - (a - 1.0) * c + beta
            val b0 = a * ((a + 1.0) + (a - 1.0) * c + beta)
            val b1 = -2.0 * a * ((a - 1.0) + (a + 1.0) * c)
            val b2 = a * ((a + 1.0) + (a - 1.0) * c - beta)
            val a1 = 2.0 * ((a - 1.0) - (a + 1.0) * c)
            val a2 = (a + 1.0) - (a - 1.0) * c - beta
            return Biquad(b0 / a0, b1 / a0, b2 / a0, a1 / a0, a2 / a0)
        }
    }
}

/** FIR approximation of a fractional difference: PSD slope is approximately +6*d dB/octave. */
private class FractionalDifferentiator(
    order: Double,
    taps: Int,
    private val gain: Double
) {
    private val coefficients = DoubleArray(taps)
    private val history = DoubleArray(taps)
    private var writeIndex = 0

    init {
        require(order in 0.0..1.0)
        require(taps >= 2)
        coefficients[0] = 1.0
        for (index in 1 until taps) {
            coefficients[index] = coefficients[index - 1] * (index - 1.0 - order) / index
        }
    }

    fun process(input: Double): Double {
        history[writeIndex] = input
        var output = 0.0
        var readIndex = writeIndex
        for (coefficient in coefficients) {
            output += coefficient * history[readIndex]
            readIndex--
            if (readIndex < 0) readIndex = history.lastIndex
        }
        writeIndex++
        if (writeIndex == history.size) writeIndex = 0
        return output * gain
    }
}
