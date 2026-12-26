package sprout.spi;

import java.util.List;

/**
 * Was eine Zeichentechnik von einer Welt sehen darf. Intern; wird von World bereitgestellt.
 * Alle Aufrufe von paint() geschehen unter der Sperre der Bibliothek.
 */
public interface Scene {

    int width();

    int height();

    String title();

    /** Hintergrundfarbe als ARGB-Zahl. */
    int background();

    /** Zeichnet die ganze Welt. Muss unter lock() aufgerufen werden. */
    void paint(Painter painter);

    /** Die Sperre, unter der gezeichnet werden muss. */
    Object lock();

    /** Eine Taste wurde gedrückt oder losgelassen. Tastennamen wie bei Keyboard ("left", "a", "space"). */
    void key(String name, boolean down);

    /** Ein getipptes Zeichen (mit Umlauten und Großbuchstaben), z. B. für Textfelder. */
    default void typed(char c) {
    }

    /** Text aus der Zwischenablage, alles auf einmal. */
    default void pasted(String text) {
    }

    /** Das Fenster hat die Tastatur verloren; das Loslassen gedrückter Tasten wird nicht mehr gemeldet. */
    default void inputLost() {
    }

    /** Die Maus wurde bewegt. Koordinaten in Pixeln der Welt. */
    void mouseMoved(double x, double y);

    /** Die Maustaste wurde gedrückt oder losgelassen. */
    void mouseButton(boolean down);

    /**
     * Das Fenster wurde geschlossen oder von außen entfernt. BlueJ entfernt zum Beispiel beim Übersetzen alle
     * Fenster, lässt aber die Java-Maschine samt Sprout weiterlaufen; die Welt darf danach nicht mehr als
     * aktive Welt gelten. Kann mehrmals aufgerufen werden.
     */
    void closed();

    // Bedienleiste und Inspektor

    /** Ob die Welt einen Takt hat, also start() schon einmal aufgerufen wurde. */
    boolean hasTicker();

    boolean isRunning();

    void setRunning(boolean running);

    /** Was im Programm zuletzt schiefging, als kurzer Text für die Bedienleiste, oder null. */
    default String problem() {
        return null;
    }

    /** Führt genau einen Takt aus, wenn der Takt angehalten ist. */
    void step();

    void setSlowMotion(boolean slow);

    /** Die oberste Figur an der Stelle oder null. Das Ergebnis ist nur für describe() bestimmt. */
    Object pick(double x, double y);

    /** Zeilen für den Inspektor; leer, wenn die Figur nicht mehr in der Welt ist. */
    List<String> describe(Object picked);

    /** Zeichnet Umrisse und Mittelpunkte aller Figuren; die ausgewählte hervorgehoben. Unter lock() aufrufen. */
    void paintOutlines(Painter painter, Object selected);
}
