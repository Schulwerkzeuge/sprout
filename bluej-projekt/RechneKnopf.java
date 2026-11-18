import sprout.*;

/** Ein eigener Knopf: Was beim Klicken passiert, steht in onClick() – wie bei jeder anderen Figur. */
public class RechneKnopf extends Button {

    private TextField eingabe;
    private Text ausgabe;

    public RechneKnopf(double x, double y, TextField eingabe, Text ausgabe) {
        super(x, y, "Umrechnen");
        this.eingabe = eingabe;
        this.ausgabe = ausgabe;
    }

    @Override
    public void onClick() {
        if (eingabe.isNumber()) {
            ausgabe.setText(eingabe.getNumber() * 9 / 5 + 32 + " °F");
        } else {
            ausgabe.setText("Bitte eine Zahl eingeben");
        }
    }
}
