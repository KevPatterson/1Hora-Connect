package com.onehora.connect.battery

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IphoneAccevBatteryParserTest {
    @Test
    fun parsesObservedAut212FullBatteryPayload() {
        val reading = IphoneAccevBatteryParser.parse(arrayOf(1, 1, 9))
        assertEquals(9, reading?.indicatorValue)
        assertEquals(100, reading?.percent)
    }

    @Test
    fun followsAospTenPercentSteps() {
        assertEquals(10, IphoneAccevBatteryParser.parse(arrayOf(1, 1, 0))?.percent)
        assertEquals(50, IphoneAccevBatteryParser.parse(arrayOf(1, 1, 4))?.percent)
        assertEquals(90, IphoneAccevBatteryParser.parse(arrayOf(1, 1, 8))?.percent)
        assertEquals(100, IphoneAccevBatteryParser.parse(arrayOf(1, 1, 9))?.percent)
    }


    @Test
    fun parsesObservedAut212RightEarbudNinetyPercentPayload() {
        val reading = IphoneAccevBatteryParser.parse(arrayOf(1, 1, 8))
        assertEquals(8, reading?.indicatorValue)
        assertEquals(90, reading?.percent)
    }

    @Test
    fun parsesStringAndCommaSeparatedPayloads() {
        assertEquals(100, IphoneAccevBatteryParser.parse(arrayOf("1", "1", "9"))?.percent)
        assertEquals(100, IphoneAccevBatteryParser.parse(arrayOf("1,1,9"))?.percent)
    }

    @Test
    fun ignoresOtherIndicators() {
        assertNull(IphoneAccevBatteryParser.parse(arrayOf(1, 2, 7)))
    }

    @Test
    fun rejectsMalformedAndOutOfRangePayloads() {
        assertNull(IphoneAccevBatteryParser.parse(arrayOf(1, 1)))
        assertNull(IphoneAccevBatteryParser.parse(arrayOf(1, 1, 10)))
        assertNull(IphoneAccevBatteryParser.parse(arrayOf(2, 1, 9)))
        assertNull(IphoneAccevBatteryParser.parse(null))
    }
}
