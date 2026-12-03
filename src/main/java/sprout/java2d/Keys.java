package sprout.java2d;

import java.awt.Toolkit;
import java.awt.datatransfer.DataFlavor;
import java.awt.event.KeyEvent;
import java.util.Map;

import sprout.spi.Scene;

/**
 * Übersetzt Java-Tastencodes in die Tastennamen von Sprout ("a", "7", "left", "space" …), so wie sie in
 * {@code Keyboard.isDown("left")} und {@code onKey(String key)} vorkommen.
 */
final class Keys {

    /** Tasten mit Namen; Buchstaben und Ziffern werden in {@link #name(KeyEvent)} gesondert behandelt. */
    private static final Map<Integer, String> NAMED = Map.ofEntries(
        Map.entry(KeyEvent.VK_LEFT, "left"),
        Map.entry(KeyEvent.VK_RIGHT, "right"),
        Map.entry(KeyEvent.VK_UP, "up"),
        Map.entry(KeyEvent.VK_DOWN, "down"),
        Map.entry(KeyEvent.VK_SPACE, "space"),
        Map.entry(KeyEvent.VK_ENTER, "enter"),
        Map.entry(KeyEvent.VK_ESCAPE, "escape"),
        Map.entry(KeyEvent.VK_BACK_SPACE, "backspace"),
        Map.entry(KeyEvent.VK_TAB, "tab"),
        Map.entry(KeyEvent.VK_SHIFT, "shift"),
        Map.entry(KeyEvent.VK_CONTROL, "control"),
        Map.entry(KeyEvent.VK_ALT, "alt"),
        Map.entry(KeyEvent.VK_DELETE, "delete"),
        Map.entry(KeyEvent.VK_HOME, "home"),
        Map.entry(KeyEvent.VK_END, "end"));

    private Keys() {
    }

    /** Der Name der Taste, z. B. "a", "7" oder "left"; null für Tasten, die Sprout nicht kennt. */
    static String name(KeyEvent e) {
        int code = e.getKeyCode();
        if (code >= KeyEvent.VK_A && code <= KeyEvent.VK_Z) {
            return String.valueOf((char) ('a' + code - KeyEvent.VK_A));
        }
        if (code >= KeyEvent.VK_0 && code <= KeyEvent.VK_9) {
            return String.valueOf((char) ('0' + code - KeyEvent.VK_0));
        }
        // die Ziffern des Ziffernblocks heißen genauso wie die in der obersten Reihe
        if (code >= KeyEvent.VK_NUMPAD0 && code <= KeyEvent.VK_NUMPAD9) {
            return String.valueOf((char) ('0' + code - KeyEvent.VK_NUMPAD0));
        }
        return NAMED.get(code);
    }

    /** Strg+V, auf dem Mac Cmd+V. */
    static boolean isPaste(KeyEvent e) {
        return e.getKeyCode() == KeyEvent.VK_V && (e.isControlDown() || e.isMetaDown());
    }

    /** Tippt den Text aus der Zwischenablage Zeichen für Zeichen (für Textfelder); Zeilenumbrüche als Leerzeichen. */
    static void paste(Scene scene) {
        try {
            Object text = Toolkit.getDefaultToolkit().getSystemClipboard().getData(DataFlavor.stringFlavor);
            if (text instanceof String string) {
                for (char c : string.toCharArray()) {
                    scene.typed(c == '\n' || c == '\r' ? ' ' : c);
                }
            }
        } catch (Exception e) {
            // keine Zwischenablage oder kein Text darin: nichts einfügen
        }
    }
}
