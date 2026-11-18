// Vorführklasse: zeigt, was in den bibliotheksfreien Lösungsklassen passiert.
// Nur diese Datei benutzt Sprout. Jede Ansicht beobachtet ein (privates) Attribut einer Lösungsklasse,
// z. B. new QueueView(praxis, "wartende"). In BlueJ geht dasselbe per Klick auf der Objektleiste.
import sprout.*;
import sprout.viz.*;

void main() {
    World welt = new World(1100, 720);
    welt.setBackground("#fafafa");
    Text hinweis = new Text(550, 690, "");
    hinweis.setSize(18);

    Browser browser = new Browser("start.de");
    Wartezimmer praxis = new Wartezimmer();
    Playlist liste = new Playlist();
    Zahlenbaum zahlen = new Zahlenbaum();

    new StackView(browser, "verlauf", 130, 330);
    new QueueView(praxis, "wartende", 640, 100);
    ListView lv = new ListView(liste, "titel", 640, 300);
    new TreeView(zahlen, "baum", 640, 540);

    schritt(hinweis, "browser.besuche(\"wiki.de\")", () -> browser.besuche("wiki.de"));
    schritt(hinweis, "browser.besuche(\"karte.de\")", () -> browser.besuche("karte.de"));
    schritt(hinweis, "browser.zurueck()", () -> browser.zurueck());
    for (String n : new String[] {"Ali", "Bea", "Cem"}) {
        schritt(hinweis, "praxis.kommtAn(\"" + n + "\")", () -> praxis.kommtAn(n));
    }
    schritt(hinweis, "praxis.naechsterBitte()", () -> praxis.naechsterBitte());
    for (String t : new String[] {"Intro", "Sommer", "Regen", "Finale"}) {
        schritt(hinweis, "liste.hinzufuegen(\"" + t + "\")", () -> liste.hinzufuegen(t));
    }
    schritt(hinweis, "liste.abspielen()", () -> liste.abspielen());
    schritt(hinweis, "liste.weiter()", () -> liste.weiter());
    schritt(hinweis, "liste.aktuellenEntfernen()", () -> liste.aktuellenEntfernen());
    lv.showDetails(true);
    schritt(hinweis, "Knotendarstellung: lv.showDetails(true)", () -> { });
    for (int z : new int[] {50, 30, 70, 20, 40, 60, 80}) {
        schritt(hinweis, "zahlen.einfuegen(" + z + ")", () -> zahlen.einfuegen(z));
    }
    hinweis.setText("fertig");
}

void schritt(Text hinweis, String code, Runnable aktion) {
    hinweis.setText(code);
    aktion.run();
    World.pause(900);
}
