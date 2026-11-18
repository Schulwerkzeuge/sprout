import sprout.*;

/** Schritt 3 (Takt): Der Ball bewegt sich selbstständig und prallt von den Rändern ab. */
public class Ball extends Circle {

    private double dx;
    private double dy;

    public Ball(double x, double y, double dx, double dy) {
        super(x, y, 15);
        this.dx = dx;
        this.dy = dy;
        setColor("orange");
    }

    @Override
    public void update() {
        moveBy(dx, dy);
        if (getX() < 15 || getX() > getWorld().getWidth() - 15) {
            dx = -dx;
        }
        if (getY() < 15 || getY() > getWorld().getHeight() - 15) {
            dy = -dy;
        }
    }
}
