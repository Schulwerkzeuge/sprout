import sprout.*;

/** Schritt 1 (Assoziation): Der Schneemann hat drei Kreise und bewegt sie gemeinsam. */
public class SchneemannEinzeln {

    private Circle bauch;
    private Circle brust;
    private Circle kopf;

    public SchneemannEinzeln(double x, double y) {
        bauch = new Circle(x, y + 60, 55);
        brust = new Circle(x, y - 20, 40);
        kopf = new Circle(x, y - 85, 28);
        bauch.setColor("white");
        brust.setColor("white");
        kopf.setColor("white");
    }

    public void bewegeUm(double dx, double dy) {
        bauch.moveBy(dx, dy);
        brust.moveBy(dx, dy);
        kopf.moveBy(dx, dy);
    }
}
