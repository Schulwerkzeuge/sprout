import sprout.*;

/**
 * Schritt 1 (Assoziation): Eine Ampel hat ein Gehäuse und drei Lampen.
 * Sie merkt sich ihre Phase und schaltet mit schalte() zur nächsten:
 * rot -> rot-gelb -> grün -> gelb -> rot ...
 */
public class AmpelEinzeln {

    private Rectangle gehaeuse;
    private Circle rot;
    private Circle gelb;
    private Circle gruen;
    private int phase;

    public AmpelEinzeln(double x, double y) {
        gehaeuse = new Rectangle(x, y, 70, 190);
        gehaeuse.setColor("darkgray");
        rot = new Circle(x, y - 60, 25);
        gelb = new Circle(x, y, 25);
        gruen = new Circle(x, y + 60, 25);
        phase = 0;
        zeigePhase();
    }

    public void schalte() {
        phase = (phase + 1) % 4;
        zeigePhase();
    }

    private void zeigePhase() {
        rot.setColor(phase == 0 || phase == 1 ? "red" : "#4a1010");
        gelb.setColor(phase == 1 || phase == 3 ? "gold" : "#4a4010");
        gruen.setColor(phase == 2 ? "lime" : "#103a10");
    }
}
