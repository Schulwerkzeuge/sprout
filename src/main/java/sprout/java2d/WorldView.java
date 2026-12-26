package sprout.java2d;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.event.MouseMotionListener;
import java.util.List;

import javax.swing.JPanel;

import sprout.spi.Scene;

/**
 * Die Zeichenfläche im Fenster. Zeigt die Welt passend vergrößert oder verkleinert und gibt Maus und Tastatur
 * an die Welt weiter, Mauspositionen umgerechnet in Weltkoordinaten.
 */
final class WorldView extends JPanel implements KeyListener, MouseListener, MouseMotionListener, FocusListener {

    /** Grau um die Welt, wenn das Fenster ein anderes Seitenverhältnis hat als die Welt. */
    private static final Color MARGIN_COLOR = new Color(0xb0bec5);
    /** Zwischen 100 % und diesem Wert bleibt die Welt in Originalgröße. */
    private static final double SNAP_TO_ORIGINAL = 1.04;
    private static final double MIN_SCALE = 0.05;

    // Aussehen des Inspektor-Kastens oben links
    private static final int INSPECTOR_FONT_SIZE = 13;
    private static final int INSPECTOR_MARGIN = 8;
    private static final int INSPECTOR_PADDING_X = 10;
    private static final int INSPECTOR_PADDING_Y = 6;
    private static final int INSPECTOR_CORNER = 12;
    private static final Color INSPECTOR_BACKGROUND = new Color(255, 255, 255, 230);
    private static final Color INSPECTOR_BORDER = new Color(0xd81b60);
    private static final Color INSPECTOR_TEXT = new Color(0x263238);

    private final Scene scene;
    private boolean inspecting;
    /** Die im Inspektor angeklickte Figur oder null. */
    private Object selected;
    /** Wie groß ein Weltpixel gerade auf dem Bildschirm ist, und wo die Welt in der Zeichenfläche beginnt. */
    private double scale = 1;
    private double offsetX;
    private double offsetY;
    /** Letzte Mausposition in Weltkoordinaten; NaN, wenn die Maus nicht über der Zeichenfläche ist. */
    private volatile double mouseWorldX = Double.NaN;
    private volatile double mouseWorldY = Double.NaN;
    /** Was gerade zu sehen ist, und eine zweite Aufzeichnung zum Vergleichen (werden abwechselnd benutzt). */
    private Recording shown;
    private Recording next = new Recording();
    private final TraceLayer trace = new TraceLayer();

    WorldView(Scene scene) {
        this.scene = scene;
        setPreferredSize(new Dimension(scene.width(), scene.height()));
        setFocusable(true);
        setFocusTraversalKeysEnabled(false); // auch Tab als Taste melden
        addKeyListener(this);
        addFocusListener(this);
        addMouseListener(this);
        addMouseMotionListener(this);
    }

    void setInspecting(boolean on) {
        inspecting = on;
        selected = null;
        scene.inputLost(); // eine gerade gedrückte Maustaste meldet der Inspektor nicht mehr
        repaint();
    }

    /**
     * Für jeden Takt des Fensters (im Swing-Thread): zeichnet die Welt auf und lässt nur neu zeichnen, wenn
     * sich etwas geändert hat. Mit eingeschaltetem Inspektor wird immer neu gezeichnet, weil er die Attribute
     * der ausgewählten Figur laufend zeigt.
     */
    void nextFrame() {
        next.record(scene);
        if (inspecting || !next.sameAs(shown)) {
            Recording previous = shown;
            shown = next;
            next = previous != null ? previous : new Recording();
            repaint();
        }
    }

    // ------------------------------------------------------------------ Tastatur

    @Override
    public void keyPressed(KeyEvent e) {
        String name = Keys.name(e);
        if (name != null) {
            scene.key(name, true);
        }
        if (Keys.isPaste(e)) {
            Keys.paste(scene);
        }
    }

    /** Ein getipptes Zeichen, z. B. für Textfelder; Tastenkürzel mit Strg zählen nicht. */
    @Override
    public void keyTyped(KeyEvent e) {
        char c = e.getKeyChar();
        if (c != KeyEvent.CHAR_UNDEFINED && !e.isControlDown() && !e.isMetaDown()) {
            scene.typed(c);
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {
        String name = Keys.name(e);
        if (name != null) {
            scene.key(name, false);
        }
    }

    @Override
    public void focusGained(FocusEvent e) {
    }

    /** Ein anderes Fenster ist nach vorn gekommen, z. B. BlueJ oder sein Debugger. */
    @Override
    public void focusLost(FocusEvent e) {
        scene.inputLost();
    }

    // ------------------------------------------------------------------ Maus

    @Override
    public void mouseMoved(MouseEvent e) {
        mouseWorldX = worldX(e);
        mouseWorldY = worldY(e);
        scene.mouseMoved(mouseWorldX, mouseWorldY);
    }

    @Override
    public void mouseDragged(MouseEvent e) {
        mouseMoved(e);
    }

    @Override
    public void mouseExited(MouseEvent e) {
        mouseWorldX = Double.NaN;
        mouseWorldY = Double.NaN;
    }

    /** Im Inspektor wählt ein Klick eine Figur aus und erreicht die Welt nicht. */
    @Override
    public void mousePressed(MouseEvent e) {
        requestFocusInWindow();
        if (inspecting) {
            selected = scene.pick(worldX(e), worldY(e));
            return;
        }
        scene.mouseMoved(worldX(e), worldY(e));
        scene.mouseButton(true);
    }

    @Override
    public void mouseReleased(MouseEvent e) {
        if (inspecting) {
            return;
        }
        scene.mouseMoved(worldX(e), worldY(e));
        scene.mouseButton(false);
    }

    /** Klicks meldet die Welt selbst beim Loslassen (auch nach kurzem Ziehen); Swing meldet sie nur ohne Bewegung. */
    @Override
    public void mouseClicked(MouseEvent e) {
    }

    @Override
    public void mouseEntered(MouseEvent e) {
    }

    /** Mausposition in Weltkoordinaten, auch wenn die Welt vergrößert oder verkleinert angezeigt wird. */
    private double worldX(MouseEvent e) {
        return (e.getX() - offsetX) / scale;
    }

    private double worldY(MouseEvent e) {
        return (e.getY() - offsetY) / scale;
    }

    // ------------------------------------------------------------------ Angaben für die Bedienleiste

    /** Zum Beispiel "Maus (312|145)"; leer, wenn die Maus nicht über der Welt ist. */
    String mouseDescription() {
        double x = mouseWorldX;
        double y = mouseWorldY;
        boolean overWorld = x >= 0 && y >= 0 && x < scene.width() && y < scene.height(); // false bei NaN
        return overWorld ? "Maus (" + (int) x + "|" + (int) y + ")" : "";
    }

    /** Leer bei 100 %, sonst z. B. " · 120 %". */
    String scaleDescription() {
        long percent = Math.round(scale * 100);
        return percent == 100 ? "" : " · " + percent + " %";
    }

    // ------------------------------------------------------------------ Zeichnen

    /**
     * Die Welt füllt die Zeichenfläche so weit wie möglich, ohne verzerrt zu werden; der Rest bleibt grau.
     * Knapp über 100 % bleibt es bei 100 %, damit die Schrift scharf bleibt, wenn das Fenster nur wenig größer ist.
     */
    private void updateScale() {
        double fit = Math.min(getWidth() / (double) scene.width(), getHeight() / (double) scene.height());
        scale = fit >= 1 && fit < SNAP_TO_ORIGINAL ? 1 : Math.max(fit, MIN_SCALE);
        offsetX = Math.max(0, (getWidth() - scene.width() * scale) / 2);
        offsetY = Math.max(0, (getHeight() - scene.height() * scale) / 2);
    }

    @Override
    protected void paintComponent(Graphics g) {
        updateScale();
        Graphics2D screen = (Graphics2D) g.create();
        try {
            screen.setColor(MARGIN_COLOR);
            screen.fillRect(0, 0, getWidth(), getHeight());
            Graphics2D world = (Graphics2D) screen.create();
            try {
                world.translate(offsetX, offsetY);
                world.scale(scale, scale);
                world.clipRect(0, 0, scene.width(), scene.height());
                if (shown == null) {
                    // Swing zeichnet manchmal schon vor dem ersten Takt
                    shown = new Recording();
                    shown.record(scene);
                }
                Java2DBackend.render(shown, scene.width(), scene.height(), world, trace);
                if (inspecting) {
                    paintOutlines(world);
                }
            } finally {
                world.dispose();
            }
            if (inspecting) {
                // der Text des Inspektors in Bildschirmgröße, damit er auch verkleinert lesbar bleibt
                screen.translate(offsetX, offsetY);
                paintInspectorText(screen);
            }
        } finally {
            screen.dispose();
        }
    }

    private void paintOutlines(Graphics2D g) {
        synchronized (scene.lock()) {
            scene.paintOutlines(new Java2DPainter(g), selected);
        }
    }

    /** Ein Kasten oben links mit den Attributen der ausgewählten Figur; die erste Zeile fett. */
    private void paintInspectorText(Graphics2D g) {
        List<String> lines;
        synchronized (scene.lock()) {
            lines = selected == null ? List.of() : scene.describe(selected);
        }
        if (lines.isEmpty()) {
            selected = null; // die Figur ist inzwischen aus der Welt entfernt worden
            lines = List.of("Inspektor: Figur anklicken");
        }
        Font plain = new Font(Font.SANS_SERIF, Font.PLAIN, INSPECTOR_FONT_SIZE);
        Font bold = plain.deriveFont(Font.BOLD);
        g.setFont(plain);
        FontMetrics metrics = g.getFontMetrics();
        int textWidth = 0;
        for (String line : lines) {
            textWidth = Math.max(textWidth, metrics.stringWidth(line));
        }
        int lineHeight = metrics.getHeight();
        int boxWidth = textWidth + 2 * INSPECTOR_PADDING_X;
        int boxHeight = lineHeight * lines.size() + 2 * INSPECTOR_PADDING_Y;
        g.setColor(INSPECTOR_BACKGROUND);
        g.fillRoundRect(INSPECTOR_MARGIN, INSPECTOR_MARGIN, boxWidth, boxHeight, INSPECTOR_CORNER, INSPECTOR_CORNER);
        g.setColor(INSPECTOR_BORDER);
        g.setStroke(new BasicStroke(1.5f));
        g.drawRoundRect(INSPECTOR_MARGIN, INSPECTOR_MARGIN, boxWidth, boxHeight, INSPECTOR_CORNER, INSPECTOR_CORNER);
        g.setColor(INSPECTOR_TEXT);
        int textX = INSPECTOR_MARGIN + INSPECTOR_PADDING_X;
        int firstBaseline = INSPECTOR_MARGIN + INSPECTOR_PADDING_Y + metrics.getAscent();
        for (int i = 0; i < lines.size(); i++) {
            g.setFont(i == 0 ? bold : plain);
            g.drawString(lines.get(i), textX, firstBaseline + i * lineHeight);
        }
    }
}
