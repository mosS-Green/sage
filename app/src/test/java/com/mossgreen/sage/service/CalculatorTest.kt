package com.mossgreen.sage.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorTest {

    @Test
    fun evaluate_basicArithmetic() {
        assertEquals("14", Calculator.evaluate("2 + 3 * 4").getOrNull())
        assertEquals("10", Calculator.evaluate("(2 + 3) * 2").getOrNull())
        assertEquals("2.5", Calculator.evaluate("5 / 2").getOrNull())
        assertEquals("8", Calculator.evaluate("2 ^ 3").getOrNull())
        assertEquals("1", Calculator.evaluate("10 % 3").getOrNull())
    }

    @Test
    fun evaluate_functionsAndUnicodeOperators() {
        assertEquals("5", Calculator.evaluate("sqrt(25)").getOrNull())
        assertEquals("12", Calculator.evaluate("3 × 4").getOrNull())
        assertEquals("4", Calculator.evaluate("12 ÷ 3").getOrNull())
        assertEquals("5", Calculator.evaluate("10 − 5").getOrNull())
    }

    @Test
    fun evaluate_divideByZero_fails() {
        assertTrue(Calculator.evaluate("10 / 0").isFailure)
    }

    @Test
    fun evaluate_invalidExpression_fails() {
        assertTrue(Calculator.evaluate("").isFailure)
        assertTrue(Calculator.evaluate("2 + * 3").isFailure)
    }
}
