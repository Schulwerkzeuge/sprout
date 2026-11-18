// Stufe 2: Stau aus dem Nichts. 34 Autos auf einer Ringstraße, alle fahren nach denselben einfachen Regeln.
// Pfeil hoch/runter: Autos trödeln öfter oder seltener. Mit dem Inspektor lässt sich jedes Auto anklicken.
import sprout.*;

void main() {
    World welt = new World(800, 600);
    welt.setBackground("#8bc34a");
    new Ringstrasse(400, 300, 240, 34);
    welt.start();
}
