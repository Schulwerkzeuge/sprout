// Bedienelemente in Stufe 2: Ein eigener Knopf überschreibt onClick() – wie jede andere Figur.
import sprout.*;

void main() {
    new World(440, 220);
    Text titel = new Text(220, 40, "Grad Celsius in Fahrenheit");
    titel.setSize(20);
    TextField celsius = new TextField(150, 100, 160);
    Text ergebnis = new Text(220, 165, "");
    new RechneKnopf(330, 100, celsius, ergebnis);
    celsius.focus();
}

class RechneKnopf extends Button {
    private TextField eingabe;
    private Text ausgabe;

    RechneKnopf(double x, double y, TextField eingabe, Text ausgabe) {
        super(x, y, "Umrechnen");
        this.eingabe = eingabe;
        this.ausgabe = ausgabe;
    }

    public void onClick() {
        if (eingabe.isNumber()) {
            ausgabe.setText(eingabe.getNumber() * 9 / 5 + 32 + " °F");
        } else {
            ausgabe.setText("Bitte eine Zahl eingeben");
        }
    }
}
