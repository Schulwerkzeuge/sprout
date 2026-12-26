package sprout;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Fragt die Tastatur ab. Tasten werden mit englischen Namen angegeben:
 * Buchstaben "a" bis "z", Ziffern "0" bis "9", außerdem "left", "right", "up", "down",
 * "space", "enter", "escape", "backspace", "delete", "home", "end", "tab", "shift", "control" und "alt".
 */
public final class Keyboard {

    private static final Set<String> NAMES = new HashSet<>();
    private static final Map<String, String> GERMAN = new HashMap<>();
    private static final Set<String> PRESSED = new HashSet<>();
    private static String lastKey = "";

    static {
        for (char c = 'a'; c <= 'z'; c++) {
            NAMES.add(String.valueOf(c));
        }
        for (char c = '0'; c <= '9'; c++) {
            NAMES.add(String.valueOf(c));
        }
        for (String n : new String[] {"left", "right", "up", "down", "space", "enter", "escape",
            "backspace", "delete", "home", "end", "tab", "shift", "control", "alt"}) {
            NAMES.add(n);
        }
        String[] german = {"links", "left", "rechts", "right", "oben", "up", "hoch", "up", "unten", "down",
            "runter", "down", "leertaste", "space", "leer", "space", "eingabe", "enter", "return", "enter",
            "esc", "escape", "strg", "control", "ctrl", "control", "umschalt", "shift", "pfeil links", "left",
            "pfeil rechts", "right", "pfeil hoch", "up", "pfeil runter", "down", "entf", "delete", "entfernen", "delete",
            "rücktaste", "backspace", "löschen", "backspace", "pos1", "home", "ende", "end", "", "space"};
        for (int i = 0; i < german.length; i += 2) {
            GERMAN.put(german[i], german[i + 1]);
        }
    }

    private Keyboard() {
    }

    /** Die Anfrage liefert, ob die Taste gerade gedrückt ist, z. B. Keyboard.isPressed("left"). */
    public static boolean isPressed(String key) {
        String k = check(key);
        synchronized (PRESSED) {
            return PRESSED.contains(k);
        }
    }

    /**
     * Die Anfrage liefert den Namen der zuletzt gedrückten Taste und vergisst ihn dann.
     * Wurde seit der letzten Anfrage keine Taste gedrückt, ist das Ergebnis "" (leer).
     */
    public static String getLastKey() {
        synchronized (PRESSED) {
            String k = lastKey;
            lastKey = "";
            return k;
        }
    }

    static void key(String name, boolean down) {
        synchronized (PRESSED) {
            if (down) {
                PRESSED.add(name);
                lastKey = name;
            } else {
                PRESSED.remove(name);
            }
        }
    }

    /** Lässt alle Tasten los, wenn das Fenster das Loslassen nicht mehr mitbekommt. */
    static void releaseAll() {
        synchronized (PRESSED) {
            PRESSED.clear();
        }
    }

    private static String check(String key) {
        if (key == null) {
            throw new IllegalArgumentException("Es wurde keine Taste angegeben (null). Beispiel: \"left\".");
        }
        String k = key.trim().toLowerCase();
        if (NAMES.contains(k)) {
            return k;
        }
        String hint = GERMAN.get(k);
        throw new IllegalArgumentException("Die Taste \"" + key + "\" ist unbekannt. "
            + (hint != null ? "Meintest du \"" + hint + "\"?"
                : "Erlaubt sind Buchstaben, Ziffern und \"left\", \"right\", \"up\", \"down\", \"space\", \"enter\", "
                + "\"escape\", \"backspace\", \"delete\", \"home\", \"end\", \"tab\", \"shift\", \"control\", \"alt\"."));
    }
}
