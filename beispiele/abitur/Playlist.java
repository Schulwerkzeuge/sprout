/** Liste im Abiturstil: Eine Playlist mit aktuellem Titel. Kein Sprout, nur die Klasse List. */
public class Playlist {

    private List<String> titel;

    public Playlist() {
        titel = new List<String>();
    }

    public void hinzufuegen(String pTitel) {
        titel.append(pTitel);
    }

    public void abspielen() {
        titel.toFirst();
    }

    public void weiter() {
        titel.next();
        if (!titel.hasAccess()) {
            titel.toFirst();   // am Ende wieder von vorn
        }
    }

    public void aktuellenEntfernen() {
        titel.remove();
    }

    public String getAktuellerTitel() {
        return titel.getContent();
    }
}
