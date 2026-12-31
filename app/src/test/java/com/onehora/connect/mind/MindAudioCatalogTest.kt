package com.onehora.connect.mind

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MindAudioCatalogTest {
    @Test fun everyActivityBelongsToASelectableMode() {
        MindMode.values().forEach { mode ->
            assertTrue(MindActivity.values().any { it.mode == mode })
        }
    }

    @Test fun focusAndSleepOfferDistinctActivities() {
        assertEquals(4, MindActivity.values().count { it.mode == MindMode.FOCUS })
        assertEquals(3, MindActivity.values().count { it.mode == MindMode.SLEEP })
    }

    @Test fun attentionModulationIsAnOptionalMode() {
        assertEquals(2, MindActivity.values().count { it.mode == MindMode.ADHD_FOCUS })
    }
}
