import sprout.*;

/**
 * Schritt 2 (Vererbung): Als Gruppe ist die Ampel selbst eine Figur. Sie erbt moveBy, scale,
 * touches und auch onClick(): Ein Klick auf die Ampel schaltet sie weiter.
 */
public class Ampel extends Group {

    private Circle rot;
    private Circle gelb;
    private Circle gruen;
    private int phase;

    public Ampel(double x, double y) {
        super(x, y);
        Rectangle gehaeuse = new Rectangle(0, 0, 70, 190);
        gehaeuse.setColor("darkgray");
        add(gehaeuse);
        rot = new Circle(0, -60, 25);
        gelb = new Circle(0, 0, 25);
        gruen = new Circle(0, 60, 25);
        add(rot);
        add(gelb);
        add(gruen);
        phase = 0;
        zeigePhase();
    }

    public void schalte() {
        phase = (phase + 1) % 4;
        zeigePhase();
    }

    /** Die Anfrage liefert, ob die Ampel grün zeigt. */
    public boolean istGruen() {
        return phase == 2;
    }

    @Override
    public void onClick() {
        schalte();
    }

    private void zeigePhase() {
        rot.setColor(phase == 0 || phase == 1 ? "red" : "#4a1010");
        gelb.setColor(phase == 1 || phase == 3 ? "gold" : "#4a4010");
        gruen.setColor(phase == 2 ? "lime" : "#103a10");
    }
}
