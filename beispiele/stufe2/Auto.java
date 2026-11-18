import sprout.*;

/**
 * Ein Auto auf der Ringstraße. In jedem Takt beschleunigt es bis zur Höchstgeschwindigkeit,
 * hält Abstand zum Vordermann und trödelt manchmal grundlos ein wenig.
 * Die Farbe zeigt die Geschwindigkeit: grün schnell, rot stehend.
 */
public class Auto extends Rectangle {

    private static final double HOECHSTTEMPO = 3.0;   // Pixel pro Takt
    private static final double BESCHLEUNIGUNG = 0.03;
    private static final double MINDESTABSTAND = 6;
    private static final double REAKTIONSZEIT = 12;   // Takte

    private Ringstrasse strasse;
    private double position;   // Strecke entlang der Straße in Pixeln
    private double tempo;

    public Auto(Ringstrasse strasse, double position) {
        super(0, 0, 22, 11);
        this.strasse = strasse;
        this.position = position;
        this.tempo = HOECHSTTEMPO * 0.6;
        platziere();
    }

    @Override
    public void update() {
        double luecke = strasse.abstandZumVordermann(this);
        tempo = Math.min(tempo + BESCHLEUNIGUNG, HOECHSTTEMPO);
        tempo = Math.min(tempo, Math.max(0, (luecke - MINDESTABSTAND) / REAKTIONSZEIT));
        if (Math.random() < strasse.getTroedelwahrscheinlichkeit()) {
            tempo = Math.max(0, tempo - 0.8);
        }
        position = (position + tempo) % strasse.getLaenge();
        platziere();
        int anteil = (int) (255 * tempo / HOECHSTTEMPO);
        setColor(255 - anteil, 60 + anteil * 3 / 4, 60);
    }

    private void platziere() {
        double winkel = position / strasse.getRadius();
        moveTo(strasse.getX() + strasse.getRadius() * Math.cos(winkel),
               strasse.getY() + strasse.getRadius() * Math.sin(winkel));
        rotateTo(Math.toDegrees(winkel) + 90);
    }

    public double getPosition() {
        return position;
    }

    public double getTempo() {
        return tempo;
    }

    /** Die Anfrage liefert das Tempo in km/h, wobei die Höchstgeschwindigkeit 50 km/h entspricht. */
    public double getKmh() {
        return tempo / HOECHSTTEMPO * 50;
    }
}
