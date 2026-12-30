package com.onehora.connect.battery

/**
 * Parsed battery indication from the HFP +IPHONEACCEV vendor-specific AT command.
 *
 * AOSP maps the transmitted 0..9 indicator to a displayed percentage with
 * (indicatorValue + 1) * 10: 0 -> 10%, ... 9 -> 100%.
 */
data class HfpBatteryReading(
    val indicatorValue: Int,
    val percent: Int
)

object IphoneAccevBatteryParser {
    const val COMMAND = "+IPHONEACCEV"
    const val BATTERY_INDICATOR_TYPE = 1

    /**
     * Accepts the Object[] payload used by Android's Bluetooth stack and string
     * arrays/lists used by alternative implementations or tests.
     *
     * Expected shape: [numberOfIndicators, indicatorType, indicatorValue, ...].
     */
    fun parse(payload: Any?): HfpBatteryReading? {
        val values = flatten(payload) ?: return null
        if (values.isEmpty()) return null

        val count = values[0] ?: return null
        if (count !in 1..10 || values.size != 1 + count * 2) return null

        for (index in 0 until count) {
            val base = 1 + index * 2
            val type = values[base] ?: return null
            val value = values[base + 1] ?: return null

            if (type != BATTERY_INDICATOR_TYPE) continue
            if (value !in 0..9) return null

            return HfpBatteryReading(
                indicatorValue = value,
                percent = (value + 1) * 10
            )
        }
        return null
    }

    private fun flatten(payload: Any?): List<Int?>? {
        val elements: List<Any?> = when (payload) {
            is Array<*> -> payload.flatMap(::splitElement)
            is Iterable<*> -> payload.flatMap(::splitElement)
            else -> return null
        }

        return elements.map { element ->
            when (element) {
                is Number -> element.toInt()
                is String -> element.trim().toIntOrNull()
                else -> null
            }
        }
    }

    private fun splitElement(element: Any?): List<Any?> =
        if (element is String && element.contains(',')) {
            element.split(',').map(String::trim)
        } else {
            listOf(element)
        }
}
