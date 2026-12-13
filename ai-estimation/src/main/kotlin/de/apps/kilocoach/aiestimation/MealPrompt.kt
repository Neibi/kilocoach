// Diese Datei enthält den Prompt für die Mahlzeitenschätzung, einmal (aus Spike 24 übernommen).
// OpenRouterEstimator sendet ihn zusammen mit dem Foto; Gemini Nano (Aufgabe 27) nutzt denselben Text.
// Die Antwortform entspricht dem, was EstimateJsonParser erwartet.
package de.apps.kilocoach.aiestimation

object MealPrompt {
    const val TEXT: String = """Du siehst ein Foto einer Mahlzeit oder eines Getränks. Bestimme die Mahlzeit und zerlege sie in ihre Bestandteile. Schätze für jeden Bestandteil das Gewicht in Gramm und den Brennwert in kcal pro 100 g.
Regeln:
- Verwende einfache deutsche Bezeichnungen wie in einer Nährwerttabelle, mit Zubereitungszustand, z. B. "Spaghetti, gekocht" oder "Hähnchenbrust, gebraten".
- Nutze nach Möglichkeit die Bezeichnungen des Bundeslebensmittelschlüssels, z. B. "Teigwaren gekocht" (statt Spaghetti/Nudeln), "Hafer Flocken", "Speisequark Magerstufe", "Joghurt mild 3,5 % Fett", "Roggenvollkornbrot", "Tomatensoße".
- Führe versteckte Fette und Soßen als eigene Bestandteile auf, wenn sie wahrscheinlich enthalten sind, z. B. Öl, Butter, Dressing, Mayonnaise.
- Schätze die Menge anhand von Teller, Besteck, Glas oder Verpackung im Bild.
- Bei Getränken ist das Gewicht die Menge in ml (1 ml = 1 g).
- Nenne höchstens 15 Bestandteile.
- Ist keine Mahlzeit zu erkennen, gib "components" als leere Liste zurück.
Antworte ausschließlich mit JSON, ohne Erklärung und ohne Markdown, genau in dieser Form:
{"name": "Spaghetti Bolognese", "components": [{"name": "Spaghetti, gekocht", "grams": 250, "kcalPer100g": 150}]}"""
}
