package com.iku.backgroundlab.work

// Ağır hesaplama: 1'den limit'e kadar kaç asal sayı var?
// Bilerek YAVAŞ yöntem (deneme bölmesi) kullanıyoruz, amacımız işlemciyi yormak.
// (Eratosthenes eleği çok daha hızlı olurdu.)
object PrimeCalculator {

    fun isPrime(n: Int): Boolean {
        if (n < 2) return false
        if (n % 2 == 0) return n == 2
        var divisor = 3
        while (divisor * divisor <= n) {
            if (n % divisor == 0) return false
            divisor += 2
        }
        return true
    }

    // from..to aralığındaki asal sayıları sayar
    fun countPrimes(from: Int, to: Int): Int {
        var count = 0
        for (n in from..to) {
            if (isPrime(n)) count++
        }
        return count
    }

    // İşi 100 parçaya bölüp sayar. Her parça bitince onProgress(yüzde) çağrılır.
    // Böylece ilerleme gösterebiliyoruz ve iptal edilince en geç bir parça sonra duruyor.
    // Not: Büyük sayılar daha yavaş olduğu için son yüzdeler biraz daha uzun sürer.
    suspend fun countPrimesWithProgress(limit: Int, onProgress: suspend (Int) -> Unit): Int {
        var count = 0
        val chunk = limit / 100
        for (step in 0 until 100) {
            val from = step * chunk + 1
            val to = if (step == 99) limit else (step + 1) * chunk
            count += countPrimes(from, to)
            onProgress(step + 1)
        }
        return count
    }
}
