/** Stapel im Abiturstil: Der Zurück-Knopf eines Browsers. Kein Sprout, nur die Klasse Stack. */
public class Browser {

    private Stack<String> verlauf;
    private String aktuelleSeite;

    public Browser(String pStartseite) {
        verlauf = new Stack<String>();
        aktuelleSeite = pStartseite;
    }

    public void besuche(String pSeite) {
        verlauf.push(aktuelleSeite);
        aktuelleSeite = pSeite;
    }

    public void zurueck() {
        if (!verlauf.isEmpty()) {
            aktuelleSeite = verlauf.top();
            verlauf.pop();
        }
    }

    public String getAktuelleSeite() {
        return aktuelleSeite;
    }
}
