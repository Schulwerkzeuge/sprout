package sprout;

/** Fragt die Maus ab. Die Koordinaten beziehen sich auf die Welt, über der die Maus zuletzt war. */
public final class Mouse {

    private static double x;
    private static double y;
    private static boolean pressed;
    private static boolean clicked;

    private Mouse() {
    }

    /** Die Anfrage liefert die x-Koordinate der Maus. */
    public static synchronized double getX() {
        return x;
    }

    /** Die Anfrage liefert die y-Koordinate der Maus. */
    public static synchronized double getY() {
        return y;
    }

    /** Die Anfrage liefert, ob die Maustaste gerade gedrückt ist. */
    public static synchronized boolean isPressed() {
        return pressed;
    }

    /**
     * Die Anfrage liefert, ob seit der letzten Anfrage geklickt wurde, und vergisst den Klick dann.
     * So wird jeder Klick genau einmal gemeldet.
     */
    public static synchronized boolean wasClicked() {
        boolean result = clicked;
        clicked = false;
        return result;
    }

    static synchronized void moved(World world, double mx, double my) {
        x = mx;
        y = my;
    }

    /** Lässt die Maustaste los, ohne dass es als Klick zählt. */
    static synchronized void release() {
        pressed = false;
    }

    static synchronized void button(World world, boolean down) {
        if (pressed && !down) {
            clicked = true;
        }
        if (!pressed && down) {
            sprout.spi.PointerState.pressed(x, y);
        }
        pressed = down;
    }
}
