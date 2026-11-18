import sprout.*;

/** Schritt 2 (Vererbung): Als Gruppe erbt der Schneemann moveBy, turnRight, scale und touches. */
public class Schneemann extends Group {

    public Schneemann(double x, double y) {
        super(x, y);
        add(new Circle(0, 60, 55));
        add(new Circle(0, -20, 40));
        add(new Circle(0, -85, 28));
        setColor("white");
        setBorderColor("slategray");
        Triangle nase = new Triangle(14, -85, 10, 26);
        nase.rotateTo(90);
        nase.setColor("orange");
        add(nase);
    }
}
