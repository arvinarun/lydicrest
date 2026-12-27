package com.lydicrest.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class WeightUnitsTest {
    @Test fun unitChangesRoundTripForAnEnteredWeight() {
        assertEquals(88.18, convertWeight(40.0, "kg", "lb"), 0.001)
        assertEquals(40.0, convertWeight(88.18, "lb", "kg"), 0.001)
    }
}
