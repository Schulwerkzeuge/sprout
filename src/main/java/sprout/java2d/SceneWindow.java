package sprout.java2d;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

import javax.swing.JFrame;
import javax.swing.Timer;

import sprout.spi.Scene;

/**
 * Das Fenster einer Welt: oben die Zeichenfläche, unten die Bedienleiste.
 *
 * <p>Die Größe ist änderbar, damit das Fenster z. B. unter Windows neben BlueJ gekachelt werden kann;
 * die Welt wird dann passend vergrößert oder verkleinert (siehe {@link WorldView}).</p>
 */
final class SceneWindow {

    /** Etwa 60-mal pro Sekunde wird nachgesehen, ob sich das Bild geändert hat. */
    private static final int REPAINT_MILLIS = 16;
    /** So weit liegt jedes weitere Fenster versetzt, damit es das vorige nicht genau verdeckt. */
    private static final int WINDOW_OFFSET = 30;
    private static final int MIN_WINDOW_WIDTH = 240;
    private static final int MIN_WINDOW_HEIGHT = 180;

    private SceneWindow() {
    }

    /**
     * Öffnet das Fenster; nur im Swing-Thread aufrufen.
     *
     * @param number wie viele Fenster vorher schon geöffnet wurden
     */
    static void open(Scene scene, int number) {
        JFrame frame = new JFrame(scene.title());
        WorldView view = new WorldView(scene);
        Toolbar toolbar = Boolean.parseBoolean(System.getProperty("sprout.tools", "true")) ? new Toolbar(scene, view) : null;
        Timer repaint = new Timer(REPAINT_MILLIS, e -> {
            view.nextFrame(); // zeichnet nur neu, wenn sich etwas geändert hat
            if (toolbar != null) {
                toolbar.refresh();
            }
        });

        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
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
        if (toolbar != null) {
            frame.add(toolbar, BorderLayout.SOUTH);
            // beim Ändern der Breite bricht die Bedienleiste neu um
            frame.addComponentListener(new ComponentAdapter() {
                @Override
                public void componentResized(ComponentEvent e) {
                    toolbar.revalidate();
                }
            });
        }
        frame.setResizable(true);
        frame.pack();
        frame.setMinimumSize(new Dimension(MIN_WINDOW_WIDTH, MIN_WINDOW_HEIGHT));
        placeOnScreen(frame, WINDOW_OFFSET * number);
        frame.setVisible(true);
        view.requestFocusInWindow();
        repaint.start();
    }

    /**
     * Mittig auf dem Bildschirm, weitere Fenster jeweils etwas versetzt, aber immer ganz sichtbar. Ist die Welt
     * größer als der Bildschirm (z. B. 1200 × 720 auf einem kleinen Laptop), startet das Fenster verkleinert.
     */
    private static void placeOnScreen(JFrame frame, int offset) {
        Rectangle screen = frame.getGraphicsConfiguration().getBounds();
        Insets taskbar = Toolkit.getDefaultToolkit().getScreenInsets(frame.getGraphicsConfiguration());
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
}
