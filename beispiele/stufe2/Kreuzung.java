// Stufe 2: Zwei Ampeln. Klick auf eine Ampel schaltet sie (onClick), die Leertaste schaltet beide.
import sprout.*;

void main() {
    World welt = new World(600, 400);
    welt.setBackground("#e8eef2");
    new Text(300, 30, "Rechte Ampel anklicken – die linke kann das nicht");
    AmpelEinzeln alt = new AmpelEinzeln(150, 220);   // Schritt 1: nur über Methoden schaltbar
    Ampel neu = new Ampel(450, 220);                 // Schritt 2: reagiert selbst auf Klicks
    alt.schalte();
    welt.start();
}
