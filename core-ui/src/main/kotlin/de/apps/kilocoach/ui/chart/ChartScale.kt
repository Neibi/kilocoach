// Diese Datei enthält die reine Skalenlogik des Liniendiagramms: schöne Achsenwerte (Schritt aus {1, 2, 5}·10^k) und die lineare Abbildung
// von Datenwerten auf Pixel. Sie ist reiner Kotlin-Code ohne Compose und wird von LineChart und den Aufrufern (Achsenbereiche) genutzt.
// Gleitkommafehler werden durch Rechnen mit ganzzahligen Vielfachen der Schrittweite und Runden vermieden.
package de.apps.kilocoach.ui.chart

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.round

/** Achse mit [ticks] (aufsteigend); [min] und [max] sind der erste und letzte Tick und umfassen alle Daten. */
data class NiceAxis(val ticks: List<Double>, val min: Double, val max: Double)

object ChartScale {
    private const val EPS = 1e-9

    /**
     * Schöne Achse für Daten von [min] bis [max] mit höchstens [maxTicks] Ticks (mindestens 2).
     * Gleiche Grenzen ergeben ±1 um den Wert (drei Ticks).
     */
    fun niceTicks(min: Double, max: Double, maxTicks: Int): NiceAxis {
        val lo = minOf(min, max)
        val hi = maxOf(min, max)
        if (hi - lo < EPS) return NiceAxis(listOf(lo - 1, lo, lo + 1), lo - 1, lo + 1)
        val intervals = (maxTicks.coerceAtLeast(2) - 1)
        var step = niceStep((hi - lo) / intervals)
        while (true) {
            val first = floor(lo / step + EPS).toLong()
            val last = ceil(hi / step - EPS).toLong()
            if (last - first <= intervals) {
                val ticks = (first..last).map { clean(it * step) }
                return NiceAxis(ticks, ticks.first(), ticks.last())
            }
            step = niceStep(step * 1.5)
        }
    }

    /** Kleinster Wert aus {1, 2, 5}·10^k, der mindestens [raw] ist. */
    private fun niceStep(raw: Double): Double {
        val exp = floor(log10(raw)).toInt()
        val base = 10.0.pow(exp)
        val m = raw / base
        val factor = when {
            m <= 1 + EPS -> 1.0
            m <= 2 + EPS -> 2.0
            m <= 5 + EPS -> 5.0
            else -> 10.0
        }
        return factor * base
    }

    private fun clean(v: Double): Double = round(v * 1e9) / 1e9

    /** Bereich mit Breite > 0: gleiche Grenzen werden zu ±1 (schützt vor Division durch 0, z. B. bei einem einzigen Punkt). */
    fun safeRange(from: Double, to: Double): ClosedFloatingPointRange<Double> =
        if (abs(to - from) < EPS) (from - 1)..(to + 1) else from..to

    /** Bildet [value] aus dem Bereich [from]..[to] linear auf 0..[size] ab (die Y-Umkehrung macht das Composable). */
    fun map(value: Double, from: Double, to: Double, size: Float): Float =
        if (abs(to - from) < EPS) size / 2f else (((value - from) / (to - from)) * size).toFloat()
}
