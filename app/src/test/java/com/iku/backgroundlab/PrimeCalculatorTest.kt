package com.iku.backgroundlab

import com.iku.backgroundlab.work.PrimeCalculator
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Unit test: bilgisayarda (JVM) çalışır, emülatör gerekmez.
// Ağır hesaplamanın doğru sonuç verdiğini kontrol ediyor.
class PrimeCalculatorTest {

    @Test
    fun isPrime_asalSayilar_trueDoner() {
        assertTrue(PrimeCalculator.isPrime(2))
        assertTrue(PrimeCalculator.isPrime(3))
        assertTrue(PrimeCalculator.isPrime(97))
    }

    @Test
    fun isPrime_asalOlmayanlar_falseDoner() {
        assertFalse(PrimeCalculator.isPrime(0))
        assertFalse(PrimeCalculator.isPrime(1))
        assertFalse(PrimeCalculator.isPrime(9))
        assertFalse(PrimeCalculator.isPrime(100))
    }

    @Test
    fun countPrimes_1den100e_25AsalVar() {
        assertEquals(25, PrimeCalculator.countPrimes(1, 100))
    }

    @Test
    fun countPrimesWithProgress_sonucVeIlerlemeDogru() {
        val progressList = mutableListOf<Int>()

        val count = runBlocking {
            PrimeCalculator.countPrimesWithProgress(1000) { percent ->
                progressList.add(percent)
            }
        }

        // 1000'e kadar 168 asal sayı var
        assertEquals(168, count)
        // İlerleme 1'den 100'e kadar 100 kez bildirilmeli
        assertEquals(100, progressList.size)
        assertEquals(100, progressList.last())
    }
}
