// Diese Datei verteilt eine ganzzahlige Summe nach Gewichten so, dass die Summe exakt stimmt (Größte-Reste-Verfahren, R8).
// Genutzt von MealComposition für das Verteilen auf die freien Bestandteile (D-57, D-58).
package de.apps.kilocoach.domain.meal

object Distribution {
    /**
     * Verteilt [total] proportional zu [weights]; die Summe ist exakt [total] (R8).
     * Die ungeraden Einheiten gehen an die größten Reste, bei Gleichstand gewinnt die Listenreihenfolge.
     * Sind alle Gewichte 0, wird gleichmäßig verteilt (Rest nach Listenreihenfolge). Leere Liste -> leere Liste.
     */
    fun largestRemainder(total: Int, weights: List<Int>): List<Int> {
        require(total >= 0) { "total must be >= 0" }
        require(weights.all { it >= 0 }) { "weights must be >= 0" }
        if (weights.isEmpty()) return emptyList()
        val sum = weights.sumOf { it.toLong() }
        if (sum == 0L) {
            val n = weights.size
            return List(n) { total / n + if (it < total % n) 1 else 0 }
        }
        val floors = weights.map { (total * it.toLong() / sum).toInt() }
        val remainders = weights.map { total * it.toLong() % sum }
        var left = total - floors.sum()
        val winners = weights.indices.sortedByDescending { remainders[it] }.take(left).toSet()
        return floors.mapIndexed { i, f -> if (i in winners) f + 1 else f }
    }
}
