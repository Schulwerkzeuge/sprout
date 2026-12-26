package sprout;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Wandelt Farbangaben in ARGB-Zahlen um. Erlaubt sind englische Farbnamen ("red", "forestgreen"),
 * Hexwerte ("#FF8800") und "none" für keine Farbe. Intern.
 */
final class Colors {

    static final int NONE = 0x00000000;
    /** Der Alpha-Anteil einer deckenden Farbe. */
    static final int OPAQUE = 0xff000000;
    /** So viele verschiedene Farbtexte merkt sich der Zwischenspeicher höchstens. */
    private static final int CACHE_LIMIT = 4096;
    /** Vorgeschlagen werden nur Namen, die sich höchstens in so vielen Buchstaben unterscheiden ("gren" → "green"). */
    private static final int MAX_TYPING_ERRORS = 2;
    /** Höchstens so viele Vorschläge in einer Fehlermeldung. */
    private static final int MAX_SUGGESTIONS = 3;

    private static final Map<String, Integer> NAMES = new LinkedHashMap<>();
    private static final Map<String, String> GERMAN = new LinkedHashMap<>();

    static {
        String[] table = {
            "black", "000000", "white", "ffffff", "gray", "808080", "grey", "808080",
            "darkgray", "505050", "lightgray", "d3d3d3", "silver", "c0c0c0",
            "red", "e53935", "darkred", "8b0000", "crimson", "dc143c",
            "tomato", "ff6347", "coral", "ff7f50", "salmon", "fa8072", "orange", "fb8c00",
            "gold", "ffc107", "yellow", "fdd835", "khaki", "f0e68c", "beige", "f5f5dc",
            "green", "43a047", "darkgreen", "006400", "forestgreen", "228b22", "seagreen", "2e8b57",
            "lime", "00ff00", "lightgreen", "90ee90", "palegreen", "98fb98", "olive", "808000",
            "teal", "008080", "turquoise", "40e0d0", "cyan", "00ffff", "skyblue", "87ceeb",
            "lightskyblue", "87cefa", "lightblue", "add8e6", "steelblue", "4682b4", "royalblue", "4169e1",
            "blue", "1e88e5", "darkblue", "00008b", "navy", "000080", "indigo", "4b0082",
            "purple", "8e24aa", "mediumpurple", "9370db", "violet", "ee82ee", "orchid", "da70d6",
            "plum", "dda0dd", "magenta", "ff00ff", "pink", "ffc0cb", "brown", "8d6e63",
            "sienna", "a0522d", "chocolate", "d2691e", "tan", "d2b48c", "maroon", "800000",
            "slategray", "708090",
        };
        for (int i = 0; i < table.length; i += 2) {
            NAMES.put(table[i], 0xff000000 | Integer.parseInt(table[i + 1], 16));
        }
        String[] css = {
            "aliceblue", "f0f8ff", "antiquewhite", "faebd7", "aqua", "00ffff", "aquamarine", "7fffd4",
            "azure", "f0ffff", "bisque", "ffe4c4", "blanchedalmond", "ffebcd", "blueviolet", "8a2be2",
            "burlywood", "deb887", "cadetblue", "5f9ea0", "chartreuse", "7fff00", "cornflowerblue", "6495ed",
            "cornsilk", "fff8dc", "darkcyan", "008b8b", "darkgoldenrod", "b8860b", "darkgrey", "a9a9a9",
            "darkkhaki", "bdb76b", "darkmagenta", "8b008b", "darkolivegreen", "556b2f",
            "darkorange", "ff8c00", "darkorchid", "9932cc", "darksalmon", "e9967a", "darkseagreen", "8fbc8f",
            "darkslateblue", "483d8b", "darkslategray", "2f4f4f", "darkslategrey", "2f4f4f",
            "darkturquoise", "00ced1", "darkviolet", "9400d3", "deeppink", "ff1493", "deepskyblue", "00bfff",
            "dimgray", "696969", "dimgrey", "696969", "dodgerblue", "1e90ff", "firebrick", "b22222",
            "floralwhite", "fffaf0", "fuchsia", "ff00ff", "gainsboro", "dcdcdc", "ghostwhite", "f8f8ff",
            "goldenrod", "daa520", "greenyellow", "adff2f", "honeydew", "f0fff0", "hotpink", "ff69b4",
            "indianred", "cd5c5c", "ivory", "fffff0", "lavender", "e6e6fa", "lavenderblush", "fff0f5",
            "lawngreen", "7cfc00", "lemonchiffon", "fffacd", "lightcoral", "f08080", "lightcyan", "e0ffff",
            "lightgoldenrodyellow", "fafad2", "lightgrey", "d3d3d3", "lightpink", "ffb6c1",
            "lightsalmon", "ffa07a", "lightseagreen", "20b2aa", "lightslategray", "778899",
            "lightslategrey", "778899", "lightsteelblue", "b0c4de", "lightyellow", "ffffe0",
            "limegreen", "32cd32", "linen", "faf0e6", "mediumaquamarine", "66cdaa", "mediumblue", "0000cd",
            "mediumorchid", "ba55d3", "mediumseagreen", "3cb371", "mediumslateblue", "7b68ee",
            "mediumspringgreen", "00fa9a", "mediumturquoise", "48d1cc", "mediumvioletred", "c71585",
            "midnightblue", "191970", "mintcream", "f5fffa", "mistyrose", "ffe4e1", "moccasin", "ffe4b5",
            "navajowhite", "ffdead", "oldlace", "fdf5e6", "olivedrab", "6b8e23", "orangered", "ff4500",
            "palegoldenrod", "eee8aa", "paleturquoise", "afeeee", "palevioletred", "db7093",
            "papayawhip", "ffefd5", "peachpuff", "ffdab9", "peru", "cd853f", "powderblue", "b0e0e6",
            "rebeccapurple", "663399", "rosybrown", "bc8f8f", "saddlebrown", "8b4513", "sandybrown", "f4a460",
            "seashell", "fff5ee", "slateblue", "6a5acd", "slategrey", "708090", "snow", "fffafa",
            "springgreen", "00ff7f", "thistle", "d8bfd8", "wheat", "f5deb3", "whitesmoke", "f5f5f5",
            "yellowgreen", "9acd32",
        };
        // übrige CSS-Farbnamen mit ihren Standardwerten; die Grundfarben oben sind etwas abgemildert
        for (int i = 0; i < css.length; i += 2) {
            NAMES.putIfAbsent(css[i], 0xff000000 | Integer.parseInt(css[i + 1], 16));
        }
        String[] german = {
            "rot", "red", "dunkelrot", "darkred", "gruen", "green", "grün", "green",
            "dunkelgruen", "darkgreen", "dunkelgrün", "darkgreen", "hellgruen", "lightgreen", "hellgrün", "lightgreen",
            "blau", "blue", "dunkelblau", "darkblue", "hellblau", "lightblue", "gelb", "yellow",
            "lila", "purple", "violett", "violet", "rosa", "pink", "pink", "pink",
            "braun", "brown", "schwarz", "black", "weiss", "white", "weiß", "white",
            "grau", "gray", "hellgrau", "lightgray", "dunkelgrau", "darkgray",
            "tuerkis", "turquoise", "türkis", "turquoise", "silber", "silver", "golden", "gold",
            "keine", "none", "durchsichtig", "none",
        };
        for (int i = 0; i < german.length; i += 2) {
            GERMAN.put(german[i], german[i + 1]);
        }
    }

    private Colors() {
    }

    /** Zwischenspeicher: Text → ARGB-Zahl, damit beim Zeichnen nicht jedes Mal gesucht werden muss. */
    private static final Map<String, Integer> CACHE = new java.util.concurrent.ConcurrentHashMap<>();

    /** Prüft die Farbe (verständliche Meldung, falls unbekannt) und liefert sie so, wie sie gespeichert wird. */
    static String checked(String color) {
        value(color);
        return color.trim();
    }

    /** Ob man die Farbe sieht: Der Alpha-Anteil (die obersten 8 Bit) ist bei "none" 0. */
    static boolean isVisible(int argb) {
        return (argb >>> 24) != 0;
    }

    /** Die ARGB-Zahl zu einer gespeicherten Farbe, zwischengespeichert. */
    static int value(String color) {
        if (color == null) {
            return parse(null);
        }
        Integer argb = CACHE.get(color);
        if (argb == null) {
            argb = parse(color);
            if (CACHE.size() > CACHE_LIMIT) {
                CACHE.clear(); // z. B. Farbverläufe mit setColor(r, g, b): nicht unbegrenzt wachsen
            }
            CACHE.put(color, argb);
        }
        return argb;
    }

    /** Die Farbe aus drei Anteilen als Text, z. B. "rgb(255, 140, 0)". */
    static String rgbText(int red, int green, int blue) {
        rgb(red, green, blue);
        return "rgb(" + red + ", " + green + ", " + blue + ")";
    }

    /** Die Anfrage liefert die Farbe als ARGB-Zahl. Ist die Farbe unbekannt, gibt es eine verständliche Meldung. */
    static int parse(String color) {
        if (color == null) {
            throw new IllegalArgumentException("Es wurde keine Farbe angegeben (null). Beispiel: \"red\".");
        }
        String name = color.trim().toLowerCase();
        if (name.isEmpty()) {
            throw new IllegalArgumentException("Es wurde keine Farbe angegeben (leerer Text). Beispiel: \"red\".");
        }
        if (name.equals("none") || name.equals("transparent")) {
            return NONE;
        }
        if (name.startsWith("#")) {
            if (name.length() == "#RRGGBB".length()) {
                try {
                    return OPAQUE | Integer.parseInt(name.substring(1), 16);
                } catch (NumberFormatException e) {
                    // keine Hexziffern: Meldung direkt darunter
                }
            }
            throw new IllegalArgumentException("\"" + color + "\" ist kein gültiger Hexwert. "
                + "Ein Hexwert hat genau sechs Stellen aus 0–9 und A–F, z. B. \"#FF8800\".");
        }
        if (name.startsWith("rgb(") && name.endsWith(")")) {
            return parseRgbText(color, name);
        }
        Integer argb = NAMES.get(name);
        if (argb != null) {
            return argb;
        }
        String hint = GERMAN.get(name);
        if (hint == null) {
            hint = similarNames(name);
        }
        if (hint != null) {
            throw new IllegalArgumentException("Die Farbe \"" + color + "\" ist unbekannt. Meintest du \"" + hint + "\"?");
        }
        throw new IllegalArgumentException("Die Farbe \"" + color + "\" ist unbekannt. "
            + "Verwende einen englischen Farbnamen wie \"red\" oder einen Hexwert wie \"#FF8800\".");
    }

    /** Liest einen Text wie "rgb(255, 140, 0)", so wie rgbText ihn erzeugt. */
    private static int parseRgbText(String original, String lowerCase) {
        String[] parts = lowerCase.substring("rgb(".length(), lowerCase.length() - 1).split(",");
        if (parts.length == 3) {
            try {
                return rgb(Integer.parseInt(parts[0].trim()), Integer.parseInt(parts[1].trim()),
                    Integer.parseInt(parts[2].trim()));
            } catch (NumberFormatException e) {
                // keine ganzen Zahlen: Meldung direkt darunter
            }
        }
        throw new IllegalArgumentException("\"" + original + "\" ist keine gültige Farbe. "
            + "Beispiel: \"rgb(255, 140, 0)\" mit drei ganzen Zahlen von 0 bis 255.");
    }

    /** Der Name einer Farbe für den Inspektor: englischer Name, falls vorhanden, sonst Hexwert. */
    static String name(int argb) {
        if (!isVisible(argb)) {
            return "none";
        }
        for (Map.Entry<String, Integer> e : NAMES.entrySet()) {
            if (e.getValue() == argb) {
                return e.getKey();
            }
        }
        return String.format("#%06X", argb & 0xffffff);
    }

    /** Die Anfrage liefert die Farbe aus drei Anteilen von 0 bis 255. */
    static int rgb(int red, int green, int blue) {
        check("Rot", red);
        check("Grün", green);
        check("Blau", blue);
        return OPAQUE | (red << 16) | (green << 8) | blue;
    }

    private static void check(String name, int value) {
        if (value < 0 || value > 255) {
            throw new IllegalArgumentException("Der " + name + "anteil muss zwischen 0 und 255 liegen, war aber " + value + ".");
        }
    }

    /** Ein Tippfehler wie "gren" wird mit den ähnlichsten Namen beantwortet (höchstens zwei Zeichen Abstand). */
    /**
     * Die bekannten Farbnamen, die dem Tippfehler am nächsten kommen, z. B. "green" für "gren"; mehrere durch
     * „oder“ verbunden. null, wenn keiner nah genug ist.
     */
    private static String similarNames(String typed) {
        int bestDistance = MAX_TYPING_ERRORS + 1;
        List<String> best = new ArrayList<>();
        for (String name : NAMES.keySet()) {
            int distance = editDistance(typed, name);
            if (distance < bestDistance) {
                bestDistance = distance;
                best.clear();
            }
            if (distance == bestDistance && best.size() < MAX_SUGGESTIONS) {
                best.add(name);
            }
        }
        return best.isEmpty() ? null : String.join("\" oder \"", best);
    }

    /**
     * Levenshtein-Abstand: wie viele Buchstaben man mindestens einfügen, löschen oder ersetzen muss, um aus a
     * das Wort b zu machen. Berechnet Zeile für Zeile; previous[j] ist der Abstand von a bis zum vorigen
     * Buchstaben zu den ersten j Buchstaben von b.
     */
    private static int editDistance(String a, String b) {
        int[] previous = new int[b.length() + 1];
        int[] current = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) {
            previous[j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            current[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int replace = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                current[j] = Math.min(Math.min(current[j - 1] + 1, previous[j] + 1), previous[j - 1] + replace);
            }
            int[] swap = previous;
            previous = current;
            current = swap;
        }
        return previous[b.length()];
    }
}
