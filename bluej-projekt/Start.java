import sprout.*;
import sprout.viz.ArrayView;

/**
 * Startpunkt zum Ausprobieren in BlueJ: Rechtsklick auf die Klasse Start und eine Methode wählen.
 * Die Methoden zu Stufe 2 öffnen jeweils eine eigene Welt; ersteSchritte() und quadrat() zeichnen in die Welt, die
 * gerade offen ist (gibt es keine, öffnet sich eine). Schließen des Fensters setzt BlueJ zurück.
 */
public class Start {

    /**
     * Systemprüfung vor dem Unterricht: zeigt die Java-Version und testet Fenster, Takt, Maus und Tastatur.
     * Erwartet: ein Ball läuft hin und her; ein Klick auf „Prüfen“ meldet „Alles in Ordnung“, wenn im Feld
     * etwas getippt wurde (gern mit Umlauten).
     */
    public static void systempruefung() {
        String java = System.getProperty("java.version");
        String sprout = World.class.getPackage().getImplementationVersion(); // steht in sprout.jar
        World welt = new World(560, 300);
        Text info = new Text(280, 30, "Java " + java + " · Sprout " + sprout + " läuft");
        info.setSize(18);
        Ball ball = new Ball(60, 110, 4, 0);
        ball.setColor("tomato");
        TextField feld = new TextField(200, 190, 260);
        Text meldung = new Text(280, 255, "Ins Feld klicken, „Grüße @ Köln“ tippen, „Prüfen“ drücken.");
        meldung.setSize(14);
        new PruefKnopf(420, 190, feld, meldung);
        feld.focus();
        // Takt statt Endlosschleife: Die Methode kehrt sofort zurück, BlueJ bleibt bedienbar
        welt.start();
    }

    /** Stufe 1: Ein Ball rollt bis zur Wand. */
    public static void ersteSchritte() {
        Circle ball = new Circle(50, 100, 20);
        Rectangle wand = new Rectangle(300, 100, 20, 200);
        ball.setColor("red");
        while (!ball.touches(wand)) {
            ball.moveBy(10, 0);
            World.pause(50);
        }
        ball.setColor("blue");
    }

    /** Stufe 1: Der Stift zeichnet ein Quadrat. */
    public static void quadrat() {
        Pen stift = new Pen(300, 200);
        stift.setWidth(3);
        for (int i = 0; i < 4; i++) {
            stift.forward(150);
            stift.turnRight(90);
            World.pause(300);
        }
    }

    /** Stufe 2: Zwanzig Bälle, die Welt übernimmt die Schleife. */
    public static void baelle() {
        World welt = new World(800, 600);
        for (int i = 0; i < 20; i++) {
            new Ball(400, 300, Math.random() * 10 - 5, Math.random() * 10 - 5);
        }
        welt.start();
    }

    /** Stufe 2: Zwei Ampeln – die rechte ist eine Gruppe und reagiert selbst auf Klicks. */
    public static void ampeln() {
        World welt = new World(600, 400);
        welt.setBackground("#e8eef2");
        new Text(300, 30, "Rechte Ampel anklicken – die linke kann das nicht");
        new AmpelEinzeln(150, 220);
        new Ampel(450, 220);
        welt.start();
    }

    /** Stufe 2: Stau aus dem Nichts auf einer Ringstraße. Pfeil hoch/runter ändert das Trödeln. */
    public static void verkehr() {
        World welt = new World(800, 600);
        welt.setBackground("#8bc34a");
        new Ringstrasse(400, 300, 240, 34);
        welt.start();
    }

    /** Stufe 2: Bubblesort, sichtbar gemacht. */
    public static void sortieren() {
        new World(800, 600);
        int[] zahlen = new int[20];
        for (int i = 0; i < zahlen.length; i++) {
            zahlen[i] = 1 + (int) (Math.random() * 50);
        }
        ArrayView ansicht = new ArrayView(zahlen);
        for (int ende = zahlen.length - 1; ende > 0; ende--) {
            for (int i = 0; i < ende; i++) {
                ansicht.refresh();
                ansicht.mark(i, i + 1);
                World.pause(60);
                if (zahlen[i] > zahlen[i + 1]) {
                    int tausch = zahlen[i];
                    zahlen[i] = zahlen[i + 1];
                    zahlen[i + 1] = tausch;
                }
            }
        }
        ansicht.refresh();
    }

    /** Stufe 2: Bedienelemente – ein eigener Knopf überschreibt onClick(). */
    public static void umrechner() {
        new World(440, 220);
        Text titel = new Text(220, 40, "Grad Celsius in Fahrenheit");
        titel.setSize(20);
        TextField celsius = new TextField(150, 100, 160);
        Text ergebnis = new Text(220, 165, "");
        new RechneKnopf(330, 100, celsius, ergebnis);
        celsius.focus();
    }
}
