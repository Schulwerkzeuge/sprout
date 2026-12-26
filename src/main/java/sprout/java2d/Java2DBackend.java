package sprout.java2d;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;

import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;

import sprout.spi.Backend;
import sprout.spi.ImageHandle;
import sprout.spi.Scene;

/**
 * Zeichnet mit Java2D in einem Swing-Fenster. Intern; Lernende brauchen diese Klasse nicht.
 * Mit -Dsprout.headless=true öffnet sich kein Fenster (für automatische Tests).
 *
 * <p>Aufteilung im Paket:</p>
 * <ul>
 *   <li>{@code Java2DBackend}: Fenster öffnen, Text messen, Bilder laden, Bildschirmfotos</li>
 *   <li>{@code SceneWindow}: das Fenster mit Zeichenfläche und Bedienleiste</li>
 *   <li>{@code WorldView}: die Zeichenfläche, nimmt Maus und Tastatur entgegen</li>
 *   <li>{@code Toolbar}: die Bedienleiste unter der Welt</li>
 *   <li>{@code Keys}: Tastennamen und Einfügen aus der Zwischenablage</li>
 *   <li>{@code Recording}: zeichnet die Befehle eines Bildes auf, damit unveränderte Bilder nicht neu
 *       gezeichnet werden müssen</li>
 *   <li>{@code TraceLayer}: bewahrt lange Spuren der Stifte als Bild auf</li>
 *   <li>{@code Java2DPainter}: übersetzt die Zeichenbefehle der Figuren in Java2D</li>
 * </ul>
 */
public final class Java2DBackend implements Backend {

    /** Vorsilbe für Bilder, die in Sprout selbst liegen, z. B. "sprout:apfel.png". */
    private static final String BUILT_IN_IMAGE = "sprout:";
    /** Ein winziges Bild, nur um damit Text auszumessen. */
    private static final BufferedImage MEASURE = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);

    /** Wie viele Fenster schon geöffnet wurden; jedes weitere erscheint etwas versetzt. */
    private int windows;

    @Override
    public void open(Scene scene) {
        if (Boolean.getBoolean("sprout.headless") || GraphicsEnvironment.isHeadless()) {
            return;
        }
        int number = windows++;
        // Swing-Fenster dürfen nur im Swing-Thread erzeugt werden
        Runnable create = () -> SceneWindow.open(scene, number);
        if (SwingUtilities.isEventDispatchThread()) {
            create.run();
        } else {
            try {
                SwingUtilities.invokeAndWait(create);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (InvocationTargetException e) {
                throw new IllegalStateException("Das Fenster konnte nicht geöffnet werden.", e.getCause());
            }
        }
    }

    /** Zeichnet Hintergrund und alle Figuren, z. B. für Bildschirmfotos. */
    static void render(Scene scene, Graphics2D g) {
        Recording recording = new Recording();
        recording.record(scene);
        render(recording, scene.width(), scene.height(), g, null);
    }

    /**
     * Zeichnet ein aufgezeichnetes Bild der Welt; für das Fenster und für Bildschirmfotos derselbe Weg.
     *
     * @param trace das Zwischenbild für lange Spuren der Stifte oder null
     */
    static void render(Recording recording, int width, int height, Graphics2D g, TraceLayer trace) {
        setQuality(g);
        g.setColor(new Color(recording.background(), true));
        g.fillRect(0, 0, width, height);
        Java2DPainter painter = new Java2DPainter(g);
        if (trace != null && recording.traceLines() >= TraceLayer.WORTHWHILE_LINES) {
            trace.paint(recording, width, height, g);
            recording.replayWithoutTrace(painter);
        } else {
            recording.replay(painter);
        }
    }

    /** Kantenglättung und genaue Schrift. */
    static void setQuality(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
    }

    // ------------------------------------------------------------------ Text

    @Override
    public double[] measureText(String text, double size) {
        Graphics2D g = MEASURE.createGraphics();
        try {
            // dieselben Einstellungen wie beim Zeichnen, sonst passt die gemessene Breite nicht genau
            g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            FontMetrics metrics = g.getFontMetrics(font(size));
            return new double[] {metrics.getStringBounds(text, g).getWidth(), metrics.getAscent() + metrics.getDescent()};
        } finally {
            g.dispose();
        }
    }

    /** Die Schrift aller Texte in der Welt, in beliebiger (auch krummer) Größe. */
    static Font font(double size) {
        return new Font(Font.SANS_SERIF, Font.PLAIN, 1).deriveFont((float) size);
    }

    // ------------------------------------------------------------------ Bilder

    /**
     * Sucht das Bild zuerst als Datei (z. B. im BlueJ-Projektordner), dann im Klassenpfad.
     * Bilder mit der Vorsilbe "sprout:" liegen in Sprout selbst.
     */
    @Override
    public ImageHandle loadImage(String path) {
        if (path == null || path.isBlank()) {
            throw new IllegalArgumentException("Es wurde kein Dateiname für das Bild angegeben.");
        }
        try {
            BufferedImage image;
            if (path.startsWith(BUILT_IN_IMAGE)) {
                image = readResource("/sprout/" + path.substring(BUILT_IN_IMAGE.length()));
            } else {
                File file = new File(path);
                if (file.isFile()) {
                    image = ImageIO.read(file);
                } else {
                    image = readResource(path.startsWith("/") ? path : "/" + path);
                    if (image == null) {
                        throw new IllegalArgumentException("Die Bilddatei \"" + path + "\" wurde nicht gefunden. "
                            + "Gesucht wurde hier: " + file.getAbsolutePath() + ". Liegt das Bild im Projektordner "
                            + "und stimmt die Schreibweise (auch Groß- und Kleinschreibung)?");
                    }
                }
            }
            if (image == null) {
                // ImageIO liefert null statt einer Ausnahme, wenn es das Dateiformat nicht kennt
                throw new IllegalArgumentException("\"" + path + "\" ist kein lesbares Bild. Erlaubt sind PNG, JPG und GIF.");
            }
            return new ImageHandle(image.getWidth(), image.getHeight(), image);
        } catch (IOException e) {
            throw new IllegalArgumentException("Das Bild \"" + path + "\" konnte nicht gelesen werden: " + e.getMessage(), e);
        }
    }

    private static BufferedImage readResource(String name) throws IOException {
        try (InputStream in = Java2DBackend.class.getResourceAsStream(name)) {
            return in == null ? null : ImageIO.read(in);
        }
    }

    @Override
    public void snapshot(Scene scene, String path) {
        BufferedImage image = new BufferedImage(scene.width(), scene.height(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try {
            render(scene, g);
        } finally {
            g.dispose();
        }
        try {
            File file = new File(path);
            if (file.getParentFile() != null) {
                file.getParentFile().mkdirs();
            }
            ImageIO.write(image, "png", file);
        } catch (IOException e) {
            throw new IllegalStateException("Das Bild konnte nicht gespeichert werden: " + path, e);
        }
    }
}
