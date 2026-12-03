package sprout;

import java.util.List;

import sprout.Geometry.Part;
import sprout.Geometry.Transform;
import sprout.spi.ImageHandle;
import sprout.spi.Painter;

/**
 * Ein Bild aus einer Datei (PNG, JPG oder GIF), positioniert über seinen Mittelpunkt.
 * Der Dateiname bezieht sich auf den Projektordner, z. B. "rakete.png" oder "bilder/rakete.png".
 */
public class Picture extends Shape {

    private ImageHandle image;

    /** Der Konstruktor erzeugt ein Bild mit dem Sprout-Logo in der Mitte der Welt. */
    public Picture() {
        this(centerX(), centerY(), "sprout:logo.png");
    }

    /** Der Konstruktor erzeugt ein Bild aus der angegebenen Datei mit Mittelpunkt (x|y). */
    public Picture(double x, double y, String file) {
        super(x, y, "none");
        assignImage(file);
        ready();
    }

    /** Der Auftrag zeigt ein anderes Bild an. */
    public void setImage(String file) {
        assignImage(file);
    }

    private void assignImage(String file) {
        ImageHandle img = World.backend().loadImage(file);
        synchronized (World.LOCK) {
            image = img;
        }
    }

    /** Die Anfrage liefert die Breite des Bildes in Pixeln (ohne Skalierung). */
    public int getWidth() {
        synchronized (World.LOCK) {
            return image.width();
        }
    }

    /** Die Anfrage liefert die Höhe des Bildes in Pixeln (ohne Skalierung). */
    public int getHeight() {
        synchronized (World.LOCK) {
            return image.height();
        }
    }

    @Override
    void paintShape(Painter painter) {
        painter.image(image);
        if (Colors.isVisible(borderColor())) {
            double halfWidth = image.width() / 2.0;
            double halfHeight = image.height() / 2.0;
            painter.strokePolygon(new double[] {-halfWidth, halfWidth, halfWidth, -halfWidth}, new double[] {-halfHeight, -halfHeight, halfHeight, halfHeight}, 2, borderColor());
        }
    }

    @Override
    void addOutline(Transform toWorld, List<Part> out) {
        double halfWidth = image.width() / 2.0;
        double halfHeight = image.height() / 2.0;
        out.add(Part.polygon(toWorld, new double[] {-halfWidth, halfWidth, halfWidth, -halfWidth}, new double[] {-halfHeight, -halfHeight, halfHeight, halfHeight}));
    }
}
