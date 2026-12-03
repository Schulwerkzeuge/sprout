package sprout.java2d;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.imageio.ImageIO;
import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import sprout.spi.Backend;
import sprout.spi.ImageHandle;
import sprout.spi.Painter;
import sprout.spi.Scene;

/**
 * Zeichnet mit Java2D in einem Swing-Fenster. Intern; Lernende brauchen diese Klasse nicht.
 * Mit -Dsprout.headless=true öffnet sich kein Fenster (für automatische Tests).
 */
public final class Java2DBackend implements Backend {

    private static final BufferedImage MEASURE = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
    private static final Map<String, Integer> KEY_CODES = new HashMap<>();
    private int windows;

    static {
        String[][] named = {{"left", "37"}, {"right", "39"}, {"up", "38"}, {"down", "40"}, {"space", "32"},
            {"enter", "10"}, {"escape", "27"}, {"backspace", "8"}, {"tab", "9"}, {"shift", "16"},
            {"control", "17"}, {"alt", "18"}, {"delete", "127"}, {"home", "36"}, {"end", "35"}};
        for (String[] n : named) {
            KEY_CODES.put(n[0], Integer.parseInt(n[1]));
        }
    }

    @Override
    public void open(Scene scene) {
        if (Boolean.getBoolean("sprout.headless") || GraphicsEnvironment.isHeadless()) {
            return;
        }
        int offset = 30 * windows++;
        Runnable create = () -> createWindow(scene, offset);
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

    private void createWindow(Scene scene, int offset) {
        JFrame frame = new JFrame(scene.title());
        View view = new View(scene);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        Timer repaint = new Timer(16, null);
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                scene.closed();
            }

            /** Auch wenn das Fenster von außen entfernt wird, z. B. von BlueJ beim Übersetzen. */
            @Override
            public void windowClosed(WindowEvent e) {
                repaint.stop();
                scene.closed();
            }
        });
        frame.setLayout(new BorderLayout());
        frame.add(view, BorderLayout.CENTER);
        Toolbar bar = Boolean.parseBoolean(System.getProperty("sprout.tools", "true")) ? new Toolbar(scene, view) : null;
        if (bar != null) {
            frame.add(bar, BorderLayout.SOUTH);
        }
        // Größe änderbar, damit das Fenster unter Windows z. B. neben BlueJ gekachelt werden kann;
        // die Welt wird dann passend vergrößert oder verkleinert (siehe View)
        frame.setResizable(true);
        frame.pack();
        frame.setMinimumSize(new Dimension(MIN_WINDOW_WIDTH, MIN_WINDOW_HEIGHT));
        placeOnScreen(frame, offset);
        if (bar != null) {
            // beim Ändern der Breite bricht die Bedienleiste neu um
            frame.addComponentListener(new ComponentAdapter() {
                @Override
                public void componentResized(ComponentEvent e) {
                    bar.revalidate();
                }
            });
        }
        frame.setVisible(true);
        view.requestFocusInWindow();
        repaint.addActionListener(e -> {
            view.repaint();
            if (bar != null) {
                bar.refresh();
            }
        });
        repaint.start();
    }

    private static final int MIN_WINDOW_WIDTH = 240;
    private static final int MIN_WINDOW_HEIGHT = 180;

    /**
     * Mittig auf dem Bildschirm, weitere Fenster jeweils etwas versetzt, aber immer ganz sichtbar. Ist die Welt
     * größer als der Bildschirm (z. B. 1200 × 720 auf einem kleinen Laptop), startet das Fenster verkleinert.
     */
    private static void placeOnScreen(JFrame frame, int offset) {
        Rectangle screen = frame.getGraphicsConfiguration().getBounds();
        Insets taskbar = java.awt.Toolkit.getDefaultToolkit().getScreenInsets(frame.getGraphicsConfiguration());
        int left = screen.x + taskbar.left;
        int top = screen.y + taskbar.top;
        int maxWidth = screen.width - taskbar.left - taskbar.right;
        int maxHeight = screen.height - taskbar.top - taskbar.bottom;
        frame.setSize(Math.min(frame.getWidth(), maxWidth), Math.min(frame.getHeight(), maxHeight));
        int x = left + (maxWidth - frame.getWidth()) / 2 + offset;
        int y = top + (maxHeight - frame.getHeight()) / 2 + offset;
        frame.setLocation(Math.max(left, Math.min(x, left + maxWidth - frame.getWidth())),
            Math.max(top, Math.min(y, top + maxHeight - frame.getHeight())));
    }

    /** Die Bedienleiste unter der Welt: Takt anhalten, Einzelschritt, Zeitlupe, Inspektor; rechts daneben die Größe. */
    private static final class Toolbar extends JPanel {
        private final Scene scene;
        private final JButton run = new JButton("Anhalten");
        private final JButton step = new JButton("Einzelschritt");
        private final JToggleButton slow = new JToggleButton("Zeitlupe");
        private final JToggleButton inspect = new JToggleButton("Inspektor");
        private final JLabel status = new JLabel();
        /** Größe der Welt und, falls verkleinert oder vergrößert, der Maßstab der Anzeige. */
        private final JLabel size = new JLabel();
        /** Wo die Maus gerade in der Welt ist; leer, wenn sie nicht über der Welt ist. */
        private final JLabel mouse = new JLabel();
        private final View view;

        Toolbar(Scene scene, View view) {
            super(new FlowLayout(FlowLayout.LEFT, 6, 3));
            this.scene = scene;
            this.view = view;
            setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(0xcfd8dc)));
            for (AbstractButton b : new AbstractButton[] {run, step, slow, inspect}) {
                b.setFocusable(false);
                b.setFont(b.getFont().deriveFont(12f));
                add(b);
            }
            status.setFont(status.getFont().deriveFont(Font.PLAIN, 12f));
            status.setForeground(new Color(0x546e7a));
            add(status);
            size.setFont(status.getFont());
            size.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 0)); // etwas Abstand zur Anzeige des Takts
            size.setForeground(status.getForeground());
            size.setToolTipText("Größe der Welt in Pixeln; die Prozentangabe zeigt, wie groß sie gerade angezeigt wird");
            add(size);
            mouse.setFont(status.getFont());
            mouse.setForeground(status.getForeground());
            mouse.setBorder(size.getBorder());
            mouse.setToolTipText("Lage der Maus in der Welt, so wie Mouse.getX() und Mouse.getY() sie liefern");
            // feste Breite für die längste Angabe, damit die Leiste beim Bewegen der Maus nicht springt
            FontMetrics metrics = mouse.getFontMetrics(mouse.getFont());
            Insets padding = mouse.getInsets();
            mouse.setPreferredSize(new Dimension(metrics.stringWidth("Maus (4000|4000)") + padding.left + padding.right + 4,
                metrics.getHeight()));
            add(mouse);
            run.addActionListener(e -> {
                scene.setRunning(!scene.isRunning());
                view.requestFocusInWindow();
            });
            step.addActionListener(e -> {
                scene.step();
                view.requestFocusInWindow();
            });
            slow.addActionListener(e -> {
                scene.setSlowMotion(slow.isSelected());
                view.requestFocusInWindow();
            });
            inspect.addActionListener(e -> {
                view.setInspecting(inspect.isSelected());
                view.requestFocusInWindow();
            });
            refresh();
        }

        /**
         * Nie breiter als das Fenster bzw. beim Öffnen als die Welt: Wird es zu eng, bricht die Leiste in eine
         * zweite Zeile um, statt das Fenster zu verbreitern (sonst bliebe neben der Zeichenfläche ein grauer Streifen).
         */
        @Override
        public Dimension getPreferredSize() {
            int maxW = getWidth() > 0 ? getWidth() : scene.width();
            FontMetrics fm = status.getFontMetrics(status.getFont());
            int statusW = Math.max(fm.stringWidth("Takt läuft langsam"), fm.stringWidth("Takt angehalten")) + 4;
            int x = 6;
            int rowH = 0;
            int h = 3;
            for (java.awt.Component c : getComponents()) {
                Dimension d = c.getPreferredSize();
                int w = c == status ? statusW : d.width;
                if (x + w + 6 > maxW && x > 6) {
                    h += rowH + 3;
                    x = 6;
                    rowH = 0;
                }
                x += w + 6;
                rowH = Math.max(rowH, d.height);
            }
            return new Dimension(maxW, h + rowH + 4);
        }

        void refresh() {
            boolean ticker = scene.hasTicker();
            boolean running = scene.isRunning();
            run.setEnabled(ticker);
            run.setText(running || !ticker ? "Anhalten" : "Weiter");
            step.setEnabled(ticker && !running);
            slow.setEnabled(ticker);
            String text = !ticker ? "ohne Takt" : running ? (slow.isSelected() ? "Takt läuft langsam" : "Takt läuft") : "Takt angehalten";
            if (!text.equals(status.getText())) {
                status.setText(text);
            }
            String mouseText = view.mouseDescription();
            if (!mouseText.equals(mouse.getText())) {
                mouse.setText(mouseText);
            }
            String sizeText = "Welt " + scene.width() + " × " + scene.height() + view.scaleDescription();
            if (!sizeText.equals(size.getText())) {
                size.setText(sizeText);
                revalidate();
            }
        }
    }

    /** Grau um die Welt, wenn das Fenster ein anderes Seitenverhältnis hat als die Welt. */
    private static final Color MARGIN_COLOR = new Color(0xb0bec5);
    /** Zwischen 100 % und diesem Wert bleibt die Welt in Originalgröße. */
    private static final double SNAP_TO_ORIGINAL = 1.04;
    private static final double MIN_SCALE = 0.05;

    /** Die Zeichenfläche im Fenster; zeigt die Welt passend vergrößert oder verkleinert. */
    private static final class View extends JPanel {
        private final Scene scene;
        private boolean inspecting;
        private Object selected;
        /** Wie groß ein Weltpixel gerade auf dem Bildschirm ist, und wo die Welt in der Zeichenfläche beginnt. */
        private double scale = 1;
        private double offsetX;
        private double offsetY;
        /** Letzte Mausposition in Weltkoordinaten; NaN, wenn die Maus nicht über der Zeichenfläche ist. */
        private volatile double mouseWorldX = Double.NaN;
        private volatile double mouseWorldY = Double.NaN;

        void setInspecting(boolean on) {
            inspecting = on;
            selected = null;
        }

        View(Scene scene) {
            this.scene = scene;
            setPreferredSize(new Dimension(scene.width(), scene.height()));
            setFocusable(true);
            setFocusTraversalKeysEnabled(false); // auch Tab als Taste melden
            addKeyListener(new KeyAdapter() {
                @Override
                public void keyPressed(KeyEvent e) {
                    String name = keyName(e);
                    if (name != null) {
                        scene.key(name, true);
                    }
                    if (e.getKeyCode() == KeyEvent.VK_V && (e.isControlDown() || e.isMetaDown())) {
                        paste(scene);
                    }
                }

                @Override
                public void keyTyped(KeyEvent e) {
                    char c = e.getKeyChar();
                    if (c != KeyEvent.CHAR_UNDEFINED && !e.isControlDown() && !e.isMetaDown()) {
                        scene.typed(c);
                    }
                }

                @Override
                public void keyReleased(KeyEvent e) {
                    String name = keyName(e);
                    if (name != null) {
                        scene.key(name, false);
                    }
                }
            });
            MouseAdapter mouse = new MouseAdapter() {
                @Override
                public void mouseMoved(MouseEvent e) {
                    remember(e);
                    scene.mouseMoved(worldX(e), worldY(e));
                }

                @Override
                public void mouseDragged(MouseEvent e) {
                    remember(e);
                    scene.mouseMoved(worldX(e), worldY(e));
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    mouseWorldX = Double.NaN;
                    mouseWorldY = Double.NaN;
                }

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
            };
            addMouseListener(mouse);
            addMouseMotionListener(mouse);
        }

        /** Mausposition in Weltkoordinaten, auch wenn die Welt vergrößert oder verkleinert angezeigt wird. */
        private double worldX(MouseEvent e) {
            return (e.getX() - offsetX) / scale;
        }

        private double worldY(MouseEvent e) {
            return (e.getY() - offsetY) / scale;
        }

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

        private void remember(MouseEvent e) {
            mouseWorldX = worldX(e);
            mouseWorldY = worldY(e);
        }

        /** Für die Bedienleiste: z. B. "Maus (312|145)"; leer, wenn die Maus nicht über der Welt ist. */
        String mouseDescription() {
            double x = mouseWorldX;
            double y = mouseWorldY;
            boolean overWorld = x >= 0 && y >= 0 && x < scene.width() && y < scene.height(); // false bei NaN
            return overWorld ? "Maus (" + (int) x + "|" + (int) y + ")" : "";
        }

        /** Für die Bedienleiste: leer bei 100 %, sonst z. B. " · 120 %". */
        String scaleDescription() {
            long percent = Math.round(scale * 100);
            return percent == 100 ? "" : " · " + percent + " %";
        }

        @Override
        protected void paintComponent(Graphics g) {
            updateScale();
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setColor(MARGIN_COLOR);
                g2.fillRect(0, 0, getWidth(), getHeight());
                Graphics2D world = (Graphics2D) g2.create();
                try {
                    world.translate(offsetX, offsetY);
                    world.scale(scale, scale);
                    world.clipRect(0, 0, scene.width(), scene.height());
                    render(scene, world);
                    if (inspecting) {
                        paintOutlines(world);
                    }
                } finally {
                    world.dispose();
                }
                if (inspecting) {
                    // der Text des Inspektors in Bildschirmgröße, damit er auch verkleinert lesbar bleibt
                    g2.translate(offsetX, offsetY);
                    paintInspectorText(g2);
                }
            } finally {
                g2.dispose();
            }
        }

        private void paintOutlines(Graphics2D g) {
            synchronized (scene.lock()) {
                scene.paintOutlines(new J2DPainter(g), selected);
            }
        }

        private void paintInspectorText(Graphics2D g) {
            List<String> lines;
            synchronized (scene.lock()) {
                lines = selected == null ? List.of() : scene.describe(selected);
            }
            if (lines.isEmpty()) {
                selected = null;
                lines = List.of("Inspektor: Figur anklicken");
            }
            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
            FontMetrics fm = g.getFontMetrics();
            int w = 0;
            for (String l : lines) {
                w = Math.max(w, fm.stringWidth(l));
            }
            int lh = fm.getHeight();
            int h = lh * lines.size() + 12;
            g.setColor(new Color(255, 255, 255, 230));
            g.fillRoundRect(8, 8, w + 20, h, 12, 12);
            g.setColor(new Color(0xd81b60));
            g.setStroke(new BasicStroke(1.5f));
            g.drawRoundRect(8, 8, w + 20, h, 12, 12);
            for (int i = 0; i < lines.size(); i++) {
                g.setFont(new Font(Font.SANS_SERIF, i == 0 ? Font.BOLD : Font.PLAIN, 13));
                g.setColor(new Color(0x263238));
                g.drawString(lines.get(i), 18, 14 + fm.getAscent() + i * lh);
            }
        }
    }

    /** Strg+V: den Text aus der Zwischenablage Zeichen für Zeichen tippen (für Textfelder). */
    private static void paste(Scene scene) {
        try {
            Object text = java.awt.Toolkit.getDefaultToolkit().getSystemClipboard()
                .getData(java.awt.datatransfer.DataFlavor.stringFlavor);
            if (text instanceof String str) {
                for (char c : str.toCharArray()) {
                    scene.typed(c == '\n' || c == '\r' ? ' ' : c);
                }
            }
        } catch (Exception e) {
            // keine Zwischenablage oder kein Text: nichts einfügen
        }
    }

    static String keyName(KeyEvent e) {
        int code = e.getKeyCode();
        if (code >= KeyEvent.VK_A && code <= KeyEvent.VK_Z) {
            return String.valueOf((char) ('a' + code - KeyEvent.VK_A));
        }
        if (code >= KeyEvent.VK_0 && code <= KeyEvent.VK_9) {
            return String.valueOf((char) ('0' + code - KeyEvent.VK_0));
        }
        if (code >= KeyEvent.VK_NUMPAD0 && code <= KeyEvent.VK_NUMPAD9) {
            return String.valueOf((char) ('0' + code - KeyEvent.VK_NUMPAD0));
        }
        for (Map.Entry<String, Integer> k : KEY_CODES.entrySet()) {
            if (k.getValue() == code) {
                return k.getKey();
            }
        }
        return null;
    }

    static void render(Scene scene, Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        synchronized (scene.lock()) {
            g.setColor(new Color(scene.background(), true));
            g.fillRect(0, 0, scene.width(), scene.height());
            scene.paint(new J2DPainter(g));
        }
    }

    // ------------------------------------------------------------------

    @Override
    public double[] measureText(String text, double size) {
        Graphics2D g = MEASURE.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            FontMetrics fm = g.getFontMetrics(font(size));
            return new double[] {fm.getStringBounds(text, g).getWidth(), fm.getAscent() + fm.getDescent()};
        } finally {
            g.dispose();
        }
    }

    private static Font font(double size) {
        return new Font(Font.SANS_SERIF, Font.PLAIN, 12).deriveFont((float) size);
    }

    @Override
    public ImageHandle loadImage(String path) {
        if (path == null || path.isBlank()) {
            throw new IllegalArgumentException("Es wurde kein Dateiname für das Bild angegeben.");
        }
        try {
            BufferedImage img;
            if (path.startsWith("sprout:")) {
                img = readResource("/sprout/" + path.substring(7));
            } else {
                File f = new File(path);
                if (f.isFile()) {
                    img = ImageIO.read(f);
                } else {
                    img = readResource(path.startsWith("/") ? path : "/" + path);
                    if (img == null) {
                        throw new IllegalArgumentException("Die Bilddatei \"" + path + "\" wurde nicht gefunden. "
                            + "Gesucht wurde hier: " + f.getAbsolutePath() + ". Liegt das Bild im Projektordner "
                            + "und stimmt die Schreibweise (auch Groß- und Kleinschreibung)?");
                    }
                }
            }
            if (img == null) {
                throw new IllegalArgumentException("\"" + path + "\" ist kein lesbares Bild. Erlaubt sind PNG, JPG und GIF.");
            }
            return new ImageHandle(img.getWidth(), img.getHeight(), img);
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
        BufferedImage img = new BufferedImage(scene.width(), scene.height(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        try {
            render(scene, g);
        } finally {
            g.dispose();
        }
        try {
            File f = new File(path);
            if (f.getParentFile() != null) {
                f.getParentFile().mkdirs();
            }
            ImageIO.write(img, "png", f);
        } catch (IOException e) {
            throw new IllegalStateException("Das Bild konnte nicht gespeichert werden: " + path, e);
        }
    }

    // ------------------------------------------------------------------

    /** Übersetzt die Zeichenbefehle der Figuren in Java2D. */
    private static final class J2DPainter implements Painter {
        private final Graphics2D g;
        private final Deque<AffineTransform> stack = new ArrayDeque<>();

        J2DPainter(Graphics2D g) {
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
        public void fillEllipse(double rx, double ry, int argb) {
            g.setColor(new Color(argb, true));
            g.fill(new Ellipse2D.Double(-rx, -ry, 2 * rx, 2 * ry));
        }

        @Override
        public void strokeEllipse(double rx, double ry, double width, int argb) {
            g.setColor(new Color(argb, true));
            g.setStroke(new BasicStroke((float) width));
            g.draw(new Ellipse2D.Double(-rx, -ry, 2 * rx, 2 * ry));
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
            g.setFont(font(size));
            FontMetrics fm = g.getFontMetrics();
            double w = fm.getStringBounds(text, g).getWidth();
            double h = fm.getAscent() + fm.getDescent();
            g.drawString(text, (float) (-w / 2), (float) (-h / 2 + fm.getAscent()));
        }

        @Override
        public void image(ImageHandle image) {
            BufferedImage img = (BufferedImage) image.nativeImage();
            g.drawImage(img, AffineTransform.getTranslateInstance(-img.getWidth() / 2.0, -img.getHeight() / 2.0), null);
        }

        private static Path2D path(double[] xs, double[] ys) {
            Path2D.Double p = new Path2D.Double();
            p.moveTo(xs[0], ys[0]);
            for (int i = 1; i < xs.length; i++) {
                p.lineTo(xs[i], ys[i]);
            }
            p.closePath();
            return p;
        }
    }
}
