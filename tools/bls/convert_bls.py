# Dieses Skript liest die BLS-4.0-Excel-Datei (blsdb.de) und schreibt Code, deutsche Bezeichnung und kcal/100 g als TSV.
# Eingaben sind Pfad der Excel-Datei und Pfad der Ausgabe als Argumente; die Spalten werden anhand ihrer Kopfzeilentexte gesucht.
# Die Ausgabe (core-data/src/main/assets/food/bls_4_0.tsv) liest FoodCatalogSeeder in core-data; das Skript läuft nur manuell, nie im Gradle-Build.
import sys

import openpyxl

COL_CODE = "BLS Code"
COL_NAME = "Lebensmittelbezeichnung"
COL_KCAL = "ENERCC Energie (Kilokalorien) [kcal/100g]"


def fmt(value):
    """Ganzzahl bleibt ganzzahlig, sonst eine Nachkommastelle wie in der Quelle."""
    number = float(value)
    return str(int(number)) if number == int(number) else repr(round(number, 1))


def main(xlsx, out):
    wb = openpyxl.load_workbook(xlsx, read_only=True, data_only=True)
    ws = wb["BLS_4_0_Daten_2025_DE"]
    rows = ws.iter_rows(values_only=True)
    header = next(rows)
    idx = {name: header.index(name) for name in (COL_CODE, COL_NAME, COL_KCAL)}
    total = written = skipped = 0
    with open(out, "w", encoding="utf-8", newline="\n") as f:
        f.write("code\tname\tkcal\n")
        for r in rows:
            code = r[idx[COL_CODE]]
            if code is None:
                continue
            total += 1
            kcal = r[idx[COL_KCAL]]
            name = str(r[idx[COL_NAME]]).replace("\t", " ").replace("\n", " ").strip()
            try:
                kcal_text = fmt(kcal)
            except (TypeError, ValueError):
                skipped += 1
                continue
            f.write(f"{str(code).strip()}\t{name}\t{kcal_text}\n")
            written += 1
    print(f"Zeilen gesamt: {total}, geschrieben: {written}, ohne Energie übersprungen: {skipped}")


if __name__ == "__main__":
    if len(sys.argv) != 3:
        sys.exit("Aufruf: convert_bls.py <BLS.xlsx> <out.tsv>")
    main(sys.argv[1], sys.argv[2])
