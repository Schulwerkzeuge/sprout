package sprout.java2d;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;

/**
 * Die Linien der Stifte als fertiges Bild. Eine Spur wird nur länger, nie anders; deshalb genügt es, in jedem Bild
 * die neu hinzugekommenen Linien dazuzumalen, statt Tausende alte noch einmal zu zeichnen. Ohne diese Klasse würde
 * ein Programm mit einem Stift im Takt immer langsamer.
 */
final class TraceLayer {

    /** Bei weniger Linien lohnt sich das Zwischenbild nicht. */
    static final int WORTHWHILE_LINES = 500;

    private BufferedImage image;
    /** Lage und Maßstab, mit denen das Bild gemalt wurde; ändern sie sich (Fenstergröße), beginnt es neu. */
    private AffineTransform paintedWith;
    /** Die schon gemalten Linien, um zu erkennen, ob die Spur gelöscht und neu begonnen wurde. */
    private double[] paintedLines = new double[0];
    private int paintedCount;

    /** Malt neue Linien dazu und legt das Zwischenbild in den Bereich der Welt (width × height). */
    void paint(Recording recording, int width, int height, Graphics2D g) {
        AffineTransform worldToScreen = g.getTransform();
        Rectangle area = worldToScreen.createTransformedShape(new Rectangle(0, 0, width, height)).getBounds();
        AffineTransform worldToImage = AffineTransform.getTranslateInstance(-area.x, -area.y);
        worldToImage.concatenate(worldToScreen);

        boolean sameSize = image != null && image.getWidth() == area.width && image.getHeight() == area.height;
        if (!sameSize || !worldToImage.equals(paintedWith) || !recording.traceBeginsWith(paintedLines, paintedCount)) {
            image = new BufferedImage(area.width, area.height, BufferedImage.TYPE_INT_ARGB_PRE);
            paintedWith = worldToImage;
            paintedCount = 0;
        }
        if (recording.traceLines() > paintedCount) {
            Graphics2D onImage = image.createGraphics();
            try {
                Java2DBackend.setQuality(onImage);
                onImage.setTransform(worldToImage);
                recording.replayTrace(new Java2DPainter(onImage), paintedCount);
            } finally {
                onImage.dispose();
            }
            paintedLines = recording.copyTrace(paintedLines, paintedCount);
            paintedCount = recording.traceLines();
        }

        Graphics2D onScreen = (Graphics2D) g.create();
        try {
            onScreen.setTransform(AffineTransform.getTranslateInstance(area.x, area.y));
            onScreen.drawImage(image, 0, 0, null);
        } finally {
            onScreen.dispose();
        }
    }
}
