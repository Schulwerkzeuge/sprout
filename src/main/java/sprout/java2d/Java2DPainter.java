package sprout.java2d;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.ArrayDeque;
import java.util.Deque;

import sprout.spi.ImageHandle;
import sprout.spi.Painter;

/** Übersetzt die Zeichenbefehle der Figuren in Java2D. */
final class Java2DPainter implements Painter {

    private final Graphics2D g;
    /** Gespeicherte Verschiebungen und Drehungen, für Gruppen mit ihren Teilfiguren. */
    private final Deque<AffineTransform> stack = new ArrayDeque<>();

    Java2DPainter(Graphics2D g) {
        this.g = g;
    }

    @Override
    public void push() {
        stack.push(g.getTransform());
    }

    @Override
    public void pop() {
        g.setTransform(stack.pop());
    }

    @Override
    public void transform(double x, double y, double rotationDegrees, double scale) {
        g.translate(x, y);
        if (rotationDegrees != 0) {
            g.rotate(Math.toRadians(rotationDegrees));
        }
        if (scale != 1) {
            g.scale(scale, scale);
        }
    }

    @Override
    public void fillEllipse(double radiusX, double radiusY, int argb) {
        g.setColor(new Color(argb, true));
        g.fill(new Ellipse2D.Double(-radiusX, -radiusY, 2 * radiusX, 2 * radiusY));
    }

    @Override
    public void strokeEllipse(double radiusX, double radiusY, double width, int argb) {
        g.setColor(new Color(argb, true));
        g.setStroke(new BasicStroke((float) width));
        g.draw(new Ellipse2D.Double(-radiusX, -radiusY, 2 * radiusX, 2 * radiusY));
    }

    @Override
    public void fillPolygon(double[] xs, double[] ys, int argb) {
        g.setColor(new Color(argb, true));
        g.fill(path(xs, ys));
    }

    @Override
    public void strokePolygon(double[] xs, double[] ys, double width, int argb) {
        g.setColor(new Color(argb, true));
        g.setStroke(new BasicStroke((float) width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(path(xs, ys));
    }

    @Override
    public void line(double x1, double y1, double x2, double y2, double width, int argb) {
        g.setColor(new Color(argb, true));
        g.setStroke(new BasicStroke((float) width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(x1, y1, x2, y2));
    }

    @Override
    public void text(String text, double size, int argb) {
        g.setColor(new Color(argb, true));
        g.setFont(Java2DBackend.font(size));
        // mittig um den Bezugspunkt, wie alle Figuren
        FontMetrics metrics = g.getFontMetrics();
        double width = metrics.getStringBounds(text, g).getWidth();
        double height = metrics.getAscent() + metrics.getDescent();
        g.drawString(text, (float) (-width / 2), (float) (-height / 2 + metrics.getAscent()));
    }

    @Override
    public void image(ImageHandle image) {
        BufferedImage picture = (BufferedImage) image.nativeImage();
        g.drawImage(picture, AffineTransform.getTranslateInstance(-picture.getWidth() / 2.0, -picture.getHeight() / 2.0), null);
    }

    private static Path2D path(double[] xs, double[] ys) {
        Path2D.Double path = new Path2D.Double();
        path.moveTo(xs[0], ys[0]);
        for (int i = 1; i < xs.length; i++) {
            path.lineTo(xs[i], ys[i]);
        }
        path.closePath();
        return path;
    }
}
