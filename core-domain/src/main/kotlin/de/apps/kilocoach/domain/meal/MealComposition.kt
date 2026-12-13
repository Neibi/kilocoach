// Diese Datei enthält die unveränderliche Mahlzeit-Zusammensetzung mit Portionsregler und Bearbeitungsregeln R1–R9 (D-57, D-58).
// Foto-UI (26), Bearbeiten-Seite (26a) und Barcode (26b) rechnen nur hierüber; kcal-Formel ist Nutrition.kcalFor, gerundet wird nur in kcal() (D-15).
// Jede Operation liefert einen neuen Stand; unzulässige Operationen liefern den unveränderten Stand (keine Exceptions).
package de.apps.kilocoach.domain.meal

import kotlin.math.roundToInt

/** Ergebnis von [MealComposition.setComponentGrams]: neuer Stand und ggf. der Wert, auf den gekappt wurde (R2). */
data class ComponentEdit(val composition: MealComposition, val clampedTo: Int?)

/** Stand der KI-Schätzung nach BLS-Abgleich, Grundlage für Regler und [MealComposition.reset]. */
data class MealBaseline(val components: List<MealComponent>, val totalGrams: Int)

/**
 * Mahlzeit aus Bestandteilen (D-57, D-58). Invariante: Σ Gramm der Bestandteile = [totalGrams].
 * Im Fallback ([editable] = false) gibt es nur [fallbackKcal], keine Bestandteile.
 * [portionFactor] ist der zuletzt angewendete Faktor (nur für den Fallback relevant).
 * [totalOpen] ist das Schloss am Gesamtgewicht (D-102): offen ändert eine Zutat nur sich selbst und G; nie persistiert.
 */
data class MealComposition(
    val name: String,
    val components: List<MealComponent>,
    val totalGrams: Int,
    val portion: PortionChoice = PortionChoice.MEDIUM,
    val baseline: MealBaseline,
    val editable: Boolean = true,
    val fallbackKcal: Int? = null,
    val portionFactor: Double = 1.0,
    val totalOpen: Boolean = false,
    private val nextId: Int = components.size,
) {
    /** kcal: Σ [Nutrition.kcalFor], erst am Ende gerundet (D-15); im Fallback round(Faktor × fallbackKcal). */
    fun kcal(): Int =
        if (!editable) {
            (portionFactor * (fallbackKcal ?: 0)).roundToInt()
        } else {
            components.sumOf { Nutrition.kcalFor(it.grams, it.kcalPer100g) }.roundToInt()
        }

    /** Speichern erlaubt bei 1–5000 kcal (D-41). */
    val canSave: Boolean get() = kcal() in 1..5000

    /** Σ Gramm der gesperrten Bestandteile. */
    fun minTotalGrams(): Int = components.filter { it.locked }.sumOf { it.grams }

    /** R4: Gesamtgewicht nur änderbar, wenn mindestens ein Bestandteil frei ist. */
    val totalEditable: Boolean get() = editable && components.any { !it.locked }

    /** Höchstgewicht für [id] (R2, bei offenem Gesamtgewicht-Schloss unbegrenzt, D-102): Gesamt − Σ andere gesperrte; ohne anderen freien Bestandteil unbegrenzt (R3). */
    fun maxGramsFor(id: String): Int =
        if (totalOpen || components.none { it.id != id && !it.locked }) {
            Int.MAX_VALUE
        } else {
            totalGrams - components.filter { it.id != id && it.locked }.sumOf { it.grams }
        }

    /** R1–R3: setzt [id] auf [grams] (>= 0), sperrt es, kappt auf [maxGramsFor] und verteilt den Rest auf die freien. */
    fun setComponentGrams(id: String, grams: Int): ComponentEdit {
        if (!editable || components.none { it.id == id }) return ComponentEdit(this, null)
        if (totalOpen) {
            val g = grams.coerceAtLeast(0)
            val edited = components.map { if (it.id == id) it.copy(grams = g, locked = true) else it }
            return ComponentEdit(copy(components = edited, totalGrams = edited.sumOf { it.grams }, portion = PortionChoice.ADJUSTED), null)
        }
        val max = maxGramsFor(id)
        val g = grams.coerceAtLeast(0).coerceAtMost(max)
        val clamped = if (g < grams) g else null
        val others = components.filter { it.id != id }
        val lockedOthers = others.filter { it.locked }.sumOf { it.grams }
        val edited = components.map { if (it.id == id) it.copy(grams = g, locked = true) else it }
        val freeOthers = others.any { !it.locked }
        val newTotal = if (freeOthers) totalGrams else lockedOthers + g
        val result = copy(components = edited, totalGrams = newTotal)
        val distributed = if (freeOthers) result.distributeFree(newTotal) else result
        return ComponentEdit(distributed, clamped)
    }

    /** D-102: kehrt nur das Schloss am Gesamtgewicht um, keine Gewichte ändern sich. */
    fun toggleTotalLock(): MealComposition = if (!editable) this else copy(totalOpen = !totalOpen)

    /** R4 (in beiden Schloss-Zuständen gleich): Gesamtgewicht auf [grams] (gekappt auf [minTotalGrams]), freie skaliert; setzt [PortionChoice.ADJUSTED]. */
    fun setTotalGrams(grams: Int): MealComposition {
        if (!totalEditable) return this
        return withTotal(grams).copy(portion = PortionChoice.ADJUSTED)
    }

    /** R5: kehrt nur das Sperrkennzeichen um. */
    fun toggleLock(id: String): MealComposition =
        if (!editable) this else copy(components = components.map { if (it.id == id) it.copy(locked = !it.locked) else it })

    /** R6: neuer gesperrter Bestandteil, [totalGrams] += [grams]. */
    fun addComponent(
        name: String,
        grams: Int,
        kcalPer100g: Double,
        source: KcalSource,
        blsCode: String? = null,
    ): MealComposition {
        if (!editable) return this
        var n = nextId
        while (components.any { it.id == "c$n" }) n++
        val g = grams.coerceAtLeast(0)
        val c = MealComponent("c$n", name, g, kcalPer100g, true, source, blsCode)
        return copy(components = components + c, totalGrams = totalGrams + g, nextId = n + 1)
    }

    /** R6: entfernt [id], [totalGrams] −= Gramm; der letzte Bestandteil bleibt (unverändert zurück). */
    fun removeComponent(id: String): MealComposition {
        val c = components.firstOrNull { it.id == id }
        if (!editable || c == null || components.size <= 1) return this
        return copy(components = components - c, totalGrams = totalGrams - c.grams)
    }

    /** R7: ändert nur Brennwert und Herkunft, keine Gewichte. */
    fun setKcalPer100g(id: String, value: Double, source: KcalSource, blsCode: String? = null): MealComposition =
        if (!editable) {
            this
        } else {
            copy(components = components.map { if (it.id == id) it.copy(kcalPer100g = value, source = source, blsCode = blsCode) else it })
        }

    /** R7 (BLS-Wahl): setzt Name, Brennwert, Herkunft und BLS-Code eines Bestandteils; keine Gewichte, keine Sperre. */
    fun setFood(id: String, name: String, kcalPer100g: Double, source: KcalSource, blsCode: String? = null): MealComposition =
        if (!editable) {
            this
        } else {
            copy(components = components.map { if (it.id == id) it.copy(name = name, kcalPer100g = kcalPer100g, source = source, blsCode = blsCode) else it })
        }

    /**
     * D-57: G = round(Faktor × baseline.totalGrams), mindestens Σ gesperrt; Rest auf die freien.
     * [PortionChoice.ADJUSTED] hat keinen Faktor (unverändert). Im Fallback wird nur Auswahl und Faktor gesetzt.
     */
    fun applyPortion(choice: PortionChoice, factors: PortionFactors): MealComposition {
        val factor = factors.factorFor(choice) ?: return this
        if (!editable) return copy(portion = choice, portionFactor = factor)
        val g = (factor * baseline.totalGrams).roundToInt()
        return withTotal(g).copy(portion = choice, portionFactor = factor)
    }

    /** R9: zurück auf [baseline], ohne Sperren, MEDIUM, Gesamtgewicht-Schloss geschlossen (D-102). */
    fun reset(): MealComposition =
        copy(
            components = baseline.components.map { it.copy(locked = false) },
            totalGrams = baseline.totalGrams,
            portion = PortionChoice.MEDIUM,
            portionFactor = 1.0,
            totalOpen = false,
            nextId = baseline.components.size,
        )

    /**
     * D-104: verankert den aktuellen Stand neu (für das Speichern ins Gericht): Grundlage = aktuelle Bestandteile ohne Sperren,
     * Bestandteile entsperrt, MEDIUM, Faktor 1,0, Schloss zu; kcal und Gramm bleiben. Im Fallback unverändert.
     */
    fun rebased(): MealComposition {
        if (!editable) return this
        val free = components.map { it.copy(locked = false) }
        return copy(
            components = free,
            baseline = MealBaseline(free, totalGrams),
            portion = PortionChoice.MEDIUM,
            portionFactor = 1.0,
            totalOpen = false,
        )
    }

    private fun withTotal(grams: Int): MealComposition {
        val g = grams.coerceAtLeast(minTotalGrams())
        return copy(totalGrams = g).distributeFree(g)
    }

    /** Verteilt [total] − Σ gesperrt nach aktuellem Gewicht auf die freien Bestandteile (Größte Reste). */
    private fun distributeFree(total: Int): MealComposition {
        val free = components.filter { !it.locked }
        if (free.isEmpty()) return this
        val shares = Distribution.largestRemainder(total - minTotalGrams(), free.map { it.grams })
        val byId = free.map { it.id }.zip(shares).toMap()
        return copy(components = components.map { c -> byId[c.id]?.let { c.copy(grams = it) } ?: c })
    }

    companion object {
        /** D-104: leere, editierbare Komposition für ein neues Gericht; kcal = 0, also nicht speicherbar, bis ein Bestandteil dazukommt. */
        fun empty(name: String): MealComposition =
            MealComposition(name = name, components = emptyList(), totalGrams = 0, baseline = MealBaseline(emptyList(), 0))

        /**
         * Aus einer KI-Schätzung. [resolved] (BLS-Abgleich, Aufgabe 26) ersetzt die KI-Bestandteile;
         * null = KI-Bestandteile mit Quelle AI und Ids "c0", "c1", … Ohne Bestandteile: Fallback (nicht editierbar).
         */
        fun fromEstimate(estimate: MealEstimate, resolved: List<MealComponent>? = null): MealComposition {
            val comps = resolved
                ?: estimate.components.mapIndexed { i, c ->
                    MealComponent("c$i", c.name, c.grams, c.kcalPer100g, false, KcalSource.AI, null)
                }
            val total = comps.sumOf { it.grams }
            return MealComposition(
                name = estimate.name,
                components = comps,
                totalGrams = total,
                baseline = MealBaseline(comps, total),
                editable = comps.isNotEmpty(),
                fallbackKcal = if (comps.isEmpty()) estimate.fallbackKcal else null,
            )
        }
    }
}
