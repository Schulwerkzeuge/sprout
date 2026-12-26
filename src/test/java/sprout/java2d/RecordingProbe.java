package sprout.java2d;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import sprout.spi.Scene;

/** Für sprout.Tests: Zugang zur paketinternen Aufzeichnung der Zeichenbefehle. */
public final class RecordingProbe {

    private RecordingProbe() {
    }

    /** Ob zwei Aufzeichnungen ohne Änderung dazwischen als gleich gelten. */
    public static boolean unchangedIsSame(Scene scene) {
        Recording first = new Recording();
        Recording second = new Recording();
        first.record(scene);
        second.record(scene);
        return first.sameAs(second);
    }

    /** Ob die Aufzeichnung bemerkt, dass change das Bild verändert. */
    public static boolean noticesChange(Scene scene, Runnable change) {
        Recording before = new Recording();
        Recording after = new Recording();
        before.record(scene);
        change.run();
        after.record(scene);
        return !before.sameAs(after);
    }

    /**
     * Zeichnet wie das Fenster mit Zwischenbild für die Spur, führt change aus und zeichnet noch einmal. Liefert den
     * größten Unterschied eines Farbanteils (0 bis 255) zum direkten Zeichnen ohne Zwischenbild.
     */
    public static int traceLayerDifference(Scene scene, Runnable change) {
        TraceLayer layer = new TraceLayer();
        picture(scene, layer);
        change.run();
        BufferedImage withLayer = picture(scene, layer);
        BufferedImage direct = picture(scene, null);
        int largest = 0;
        for (int y = 0; y < direct.getHeight(); y++) {
            for (int x = 0; x < direct.getWidth(); x++) {
                Color a = new Color(withLayer.getRGB(x, y));
                Color b = new Color(direct.getRGB(x, y));
                largest = Math.max(largest, Math.abs(a.getRed() - b.getRed()));
                largest = Math.max(largest, Math.abs(a.getGreen() - b.getGreen()));
                largest = Math.max(largest, Math.abs(a.getBlue() - b.getBlue()));
            }
        }
        return largest;
    }

    private static BufferedImage picture(Scene scene, TraceLayer layer) {
        BufferedImage image = new BufferedImage(scene.width(), scene.height(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        Recording recording = new Recording();
        recording.record(scene);
        Java2DBackend.render(recording, scene.width(), scene.height(), g, layer);
        g.dispose();
        return image;
    }
}
