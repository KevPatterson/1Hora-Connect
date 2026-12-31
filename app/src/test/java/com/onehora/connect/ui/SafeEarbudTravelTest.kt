package com.onehora.connect.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class SafeEarbudTravelTest {

    @Test
    fun requestedTravelIsPreservedWhenThereIsEnoughRoom() {
        assertEquals(12f, safeEarbudTravel(requested = 12f, available = 20f), 0.001f)
    }

    @Test
    fun requestedTravelIsClampedToAvailableRoom() {
        assertEquals(5f, safeEarbudTravel(requested = 12f, available = 5f), 0.001f)
    }

    @Test
    fun negativeAvailableRoomProducesNoTravel() {
        assertEquals(0f, safeEarbudTravel(requested = 12f, available = -3f), 0.001f)
    }

    @Test
    fun negativeRequestedTravelIsNormalized() {
        assertEquals(4f, safeEarbudTravel(requested = -4f, available = 8f), 0.001f)
    }
}
