// Stufe 1: Mit den Pfeiltasten den Korb steuern und die fallenden Äpfel fangen.
import sprout.*;

void main() {
    World.getActive().setBackground("lightskyblue");
    Rectangle korb = new Rectangle(400, 560, 100, 20);
    korb.setColor("sienna");
    Circle apfel = new Circle(400, 0, 15);
    apfel.setColor("red");
    Text anzeige = new Text(400, 30, "Gefangen: 0");
    int gefangen = 0;

    while (gefangen < 10) {
        if (Keyboard.isPressed("left")) {
            korb.moveBy(-8, 0);
        }
        if (Keyboard.isPressed("right")) {
            korb.moveBy(8, 0);
        }
        apfel.moveBy(0, 5);
        if (apfel.touches(korb)) {
            gefangen = gefangen + 1;
            anzeige.setText("Gefangen: " + gefangen);
            apfel.moveTo(50 + Math.random() * 700, 0);
        }
        if (apfel.getY() > 600) {
            apfel.moveTo(50 + Math.random() * 700, 0);
        }
        World.pause(20);
    }
    anzeige.setText("Geschafft!");
}
