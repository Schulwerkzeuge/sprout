// Vorführklasse für Datenbanken: Die Lösungsklasse Mediathek benutzt Sprout nicht.
// Die Ansicht zeigt das private Attribut db: das aktuelle Abfrageergebnis und ggf. die Fehlermeldung.
// Braucht den SQLite-Treiber (sqlite-jdbc-….jar) im Klassenpfad bzw. in BlueJ im Ordner +libs.
import sprout.*;
import sprout.viz.*;

void main() {
    World welt = new World(1000, 640);
    welt.setBackground("#fafafa");
    Text hinweis = new Text(500, 610, "");
    hinweis.setSize(18);
    Mediathek m = new Mediathek("mediathek.db");
    DatabaseView ansicht = new DatabaseView(m, "db", 500, 300);

    schritt(hinweis, "m.titelVon(\"George Orwell\")", () -> m.titelVon("George Orwell"));
    schritt(hinweis, "m.anzahlAusgeliehen()", () -> m.anzahlAusgeliehen());
    schritt(hinweis, "m.ausleihen(1, \"Mira\", \"2026-11-02\")   – INSERT liefert kein Ergebnis", () -> m.ausleihen(1, "Mira", "2026-11-02"));
    schritt(hinweis, "m.anzahlAusgeliehen()", () -> m.anzahlAusgeliehen());
    ansicht.showDetails(true);
    schritt(hinweis, "Indizes für getData()[zeile][spalte]: ansicht.showDetails(true)", () -> { });
    ansicht.showDetails(false);
    schritt(hinweis, "m.titelVon(\"Flannery O'Connor\")   – Apostroph im Namen", () -> m.titelVon("Flannery O'Connor"));
    hinweis.setText("Warum scheitert die letzte Anfrage? Stichwort: SQL-Injektion");
}

void schritt(Text hinweis, String code, Runnable aktion) {
    hinweis.setText(code);
    aktion.run();
    World.pause(2200);
}
