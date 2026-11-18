import sprout.*;
import sprout.viz.*;

/**
 * Vorführung für Netzwerke (LK) in BlueJ: Rechtsklick auf VorfuehrungNetz und starten() wählen.
 * ChatServer und ChatClient sind im Abiturstil geschrieben und benutzen Sprout nicht. Der Mithörer lauscht
 * auf Port 5001 und reicht an den Server auf Port 5000 weiter; die Clients verbinden sich deshalb mit 5001.
 *
 * Eigene Versuche: In BlueJ einen ChatServer(5000) und einen NetworkView(5001, 5000) erzeugen, dann
 * mehrere ChatClient("localhost", 5001) auf der Objektleiste und deren Methoden aufrufen. Mit
 * setHolding(true) warten Nachrichten, bis man auf ihren Pfeil klickt.
 */
public class VorfuehrungNetz {

    public static void starten() {
        World welt = new World(1100, 720);
        welt.setBackground("#fafafa");
        Text hinweis = new Text(550, 700, "");
        hinweis.setSize(18);
        ChatServer server = new ChatServer(5000);
        NetworkView mithoerer = new NetworkView(5001, 5000);
        mithoerer.setSize(1060, 650);

        ChatClient ada = new ChatClient("localhost", 5001);
        ChatClient ben = new ChatClient("localhost", 5001);
        schritt(hinweis, "ada.anmelden(\"Ada\")", () -> ada.anmelden("Ada"));
        schritt(hinweis, "ben.anmelden(\"Ada\")   – Name schon vergeben", () -> ben.anmelden("Ada"));
        schritt(hinweis, "ben.anmelden(\"Ben\")", () -> ben.anmelden("Ben"));
        schritt(hinweis, "ada.sagen(\"Hallo Ben!\")", () -> ada.sagen("Hallo Ben!"));
        mithoerer.setHolding(true);
        schritt(hinweis, "mithoerer.setHolding(true)   – Nachrichten warten auf einen Klick", () -> { });
        schritt(hinweis, "ben.sagen(\"Wer war zuerst?\") und ada.sagen(\"Ich!\")", () -> {
            ben.sagen("Wer war zuerst?");
            World.pause(300);
            ada.sagen("Ich!");
        });
        schritt(hinweis, "Klick auf Adas Nachricht: sie überholt Bens – mithoerer.release(1)", () -> mithoerer.release(1));
        schritt(hinweis, "Klick: Bens Nachricht kommt danach", () -> mithoerer.releaseNext());
        mithoerer.setHolding(false);
        schritt(hinweis, "mithoerer.setHolding(false)   – alles Wartende geht durch", () -> { });
        schritt(hinweis, "ben.abmelden()", () -> ben.abmelden());
        hinweis.setText("Welche Reihenfolge sieht Ben, welche Ada? Wer war wirklich zuerst?");
    }

    private static void schritt(Text hinweis, String code, Runnable aktion) {
        hinweis.setText(code);
        aktion.run();
        World.pause(1800);
    }
}
