// Stufe 1: Der Stift zeichnet ein Quadrat und danach eine Blüte aus 36 Quadraten.
import sprout.*;

void main() {
    Pen stift = new Pen(150, 300);
    stift.setColor("darkgreen");
    stift.setWidth(3);
    for (int i = 0; i < 4; i++) {
        stift.forward(100);
        stift.turnRight(90);
        World.pause(300);
    }

    stift.up();
    stift.moveTo(520, 300);
    stift.down();
    stift.setWidth(1);
    for (int blatt = 0; blatt < 36; blatt++) {
        stift.setColor(7 * blatt, 120, 255 - 7 * blatt);
        for (int i = 0; i < 4; i++) {
            stift.forward(90);
            stift.turnRight(90);
        }
        stift.turnRight(10);
        World.pause(40);
    }
}
