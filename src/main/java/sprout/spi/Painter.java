package sprout.spi;

/**
 * Interne Schnittstelle zwischen den Figuren und der Zeichentechnik.
 * Lernende brauchen sie nicht. Sie verwendet bewusst nur einfache Datentypen,
 * damit Sprout später auch mit anderen Techniken (z. B. im Browser) zeichnen kann.
 *
 * Farben sind ARGB-Zahlen (0xAARRGGBB). Alle Formen werden um den Ursprung
 * des aktuellen Koordinatensystems gezeichnet; verschoben und gedreht wird mit transform().
 */
public interface Painter {

    /** Merkt sich das aktuelle Koordinatensystem. */
    void push();

    /** Stellt das zuletzt gemerkte Koordinatensystem wieder her. */
    void pop();

    /** Verschiebt, dreht (Grad, im Uhrzeigersinn) und skaliert das Koordinatensystem. */
    void transform(double x, double y, double rotationDegrees, double scale);

    void fillEllipse(double radiusX, double radiusY, int argb);

    void strokeEllipse(double radiusX, double radiusY, double width, int argb);

    void fillPolygon(double[] xs, double[] ys, int argb);

    void strokePolygon(double[] xs, double[] ys, double width, int argb);

    void line(double x1, double y1, double x2, double y2, double width, int argb);

    /** Alles bisher Gezeichnete waren die Linien der Stifte; eine Zeichentechnik kann sie als Bild aufbewahren. */
    default void traceEnd() {
    }

    /** Zeichnet Text mittig um den Ursprung. */
    void text(String text, double size, int argb);

    /** Zeichnet ein Bild mittig um den Ursprung. */
    void image(ImageHandle image);
}
