import sprout.*;

/** Gehört zur Systemprüfung in Start: meldet, ob Klick und Texteingabe angekommen sind. */
public class PruefKnopf extends Button {

    private TextField feld;
    private Text meldung;

    public PruefKnopf(double x, double y, TextField feld, Text meldung) {
        super(x, y, "Prüfen");
        this.feld = feld;
        this.meldung = meldung;
    }

    @Override
    public void onClick() {
        if (feld.isEmpty()) {
            meldung.setText("Klick angekommen – jetzt noch etwas ins Feld tippen.");
        } else {
            meldung.setText("Alles in Ordnung: \"" + feld.getText() + "\"");
            meldung.setColor("seagreen");
        }
    }
}
