package io.github.smithjustinn.utils

import kotlin.test.Test
import kotlin.test.assertEquals

class NumberUtilsTest {
    @Test
    fun `formatGrouped separates thousands`() {
        assertEquals("0", formatGrouped(0))
        assertEquals("950", formatGrouped(950))
        assertEquals("7,389", formatGrouped(7389))
        assertEquals("12,450", formatGrouped(12450))
        assertEquals("1,000,000", formatGrouped(1_000_000))
    }
}
