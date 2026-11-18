package sprout.spi;

/**
 * Eine Zeichentechnik, zuerst Java2D. Intern. Welche Technik verwendet wird,
 * entscheidet die Systemeigenschaft sprout.backend (Standard: java2d).
 */
public interface Backend {

    /** Öffnet ein Fenster für die Szene. Darf aus jedem Thread aufgerufen werden. */
    void open(Scene scene);

    /** Breite und Höhe eines Textes in Pixeln. */
    double[] measureText(String text, double size);

    /** Lädt ein Bild. Wirft IllegalArgumentException mit verständlicher Meldung, wenn das nicht geht. */
    ImageHandle loadImage(String path);

    /** Zeichnet die Szene in eine PNG-Datei (für Tests und Dokumentation). */
    void snapshot(Scene scene, String path);
}
