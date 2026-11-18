package sprout.spi;

/**
 * Intern: Ort und Anzahl der Mausdrücke, festgehalten im Moment des Ereignisses. So verpasst eine Ansicht,
 * die nur beim Zeichnen nachschaut, kein Drücken – auch wenn die Maus bis zum nächsten Bild schon weiter ist.
 */
public final class PointerState {

    private static double x;
    private static double y;
    private static long presses;

    private PointerState() {
    }

    /** Wird von sprout.Mouse beim Drücken der Taste aufgerufen (Weltkoordinaten). */
    public static synchronized void pressed(double px, double py) {
        x = px;
        y = py;
        presses++;
    }

    /** Die Anzahl der bisherigen Drücke; ändert sie sich, wurde seit der letzten Anfrage gedrückt. */
    public static synchronized long presses() {
        return presses;
    }

    /** Der Ort des letzten Drückens. */
    public static synchronized double[] lastPress() {
        return new double[] {x, y};
    }
}
