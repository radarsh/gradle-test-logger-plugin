package com.adarshr.test

import kotlin.test.Ignore
import kotlin.test.Test
import kotlin.test.assertEquals

class CalculatorTest {

    @Test
    fun additionWorks() {
        assertEquals(4, 2 + 2)
    }

    @Test
    fun subtractionIsBroken() {
        assertEquals(1, 3 - 1)
    }

    @Ignore
    @Test
    fun divisionIsNotImplemented() {
        assertEquals(2, 4 / 2)
    }
}
