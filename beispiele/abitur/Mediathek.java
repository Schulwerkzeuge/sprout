/**
 * Lösungsklasse im Abiturstil: eine Schulmediathek mit der Abiturklasse DatabaseConnector.
 * Diese Klasse benutzt Sprout nicht. Datenbank: mediathek.db mit den Tabellen
 * buch(id, titel, autor, jahr) und ausleihe(buchId, name, rueckgabe).
 */
public class Mediathek {

    private DatabaseConnector db;

    public Mediathek(String pDatei) {
        db = new DatabaseConnector("", 0, pDatei, "", "");
    }

    /** Liefert die Titel aller Bücher der Autorin bzw. des Autors. */
    public List<String> titelVon(String pAutor) {
        List<String> ergebnis = new List<String>();
        db.executeStatement("SELECT titel FROM buch WHERE autor = '" + pAutor + "' ORDER BY jahr");
        QueryResult r = db.getCurrentQueryResult();
        if (r != null) {
            for (int i = 0; i < r.getRowCount(); i++) {
                ergebnis.append(r.getData()[i][0]);
            }
        }
        return ergebnis;
    }

    /** Trägt eine Ausleihe ein. */
    public void ausleihen(int pBuchId, String pName, String pRueckgabe) {
        db.executeStatement("INSERT INTO ausleihe VALUES (" + pBuchId + ", '" + pName + "', '" + pRueckgabe + "')");
    }

    /** Liefert die Anzahl der ausgeliehenen Bücher; zeigt nebenbei, wer was hat. */
    public int anzahlAusgeliehen() {
        db.executeStatement("SELECT b.titel, a.name, a.rueckgabe FROM buch b JOIN ausleihe a ON b.id = a.buchId "
            + "ORDER BY a.rueckgabe");
        QueryResult r = db.getCurrentQueryResult();
        if (r == null) {
            return 0;
        }
        return r.getRowCount();
    }
}
