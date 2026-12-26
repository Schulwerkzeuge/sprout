package sprout;

/**
 * Eine Eingabe aus dem Fenster, die darauf wartet, dass die Welt sie zustellt (siehe {@link Delivery}).
 * Klicks und Tasten werden gesammelt und erst zwischen zwei Takten verteilt, damit der Code der Lernenden
 * nie gleichzeitig in zwei Threads läuft.
 */
sealed interface Input {

    /** Ein Klick an der Stelle (x|y) in Weltkoordinaten. */
    record Click(double x, double y) implements Input {
    }

    /** Eine gedrückte Taste mit ihrem Sprout-Namen, z. B. "left" oder "a". */
    record Key(String name) implements Input {
    }

    /** Getippter Text für Textfelder: ein einzelnes Zeichen oder alles, was auf einmal eingefügt wurde. */
    record Typed(String text) implements Input {
    }
}
