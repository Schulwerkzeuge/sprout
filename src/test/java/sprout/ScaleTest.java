package sprout;

import java.awt.*;
import java.awt.event.InputEvent;
import javax.swing.*;

/**
 * Prüft mit echter Maus, dass Klicks im vergrößerten und verkleinerten Fenster die richtige Figur treffen,
 * Mouse.getX() Weltkoordinaten liefert und die Bedienleiste dieselbe Mausposition anzeigt. Braucht eine Anzeige mit 1024 × 768 Pixeln, z. B.
 * {@code xvfb-run -s "-screen 0 1024x768x24" java -cp … sprout.ScaleTest build/fensterbilder}.
 */
public class ScaleTest {
    static class Zaehler extends Circle {
        volatile int klicks;
        Zaehler(double x, double y) { super(x, y, 20); }
        @Override public void onClick() { klicks++; }
    }

    public static void main(String[] a) throws Exception {
        new java.io.File(a[0]).mkdirs();
        Robot robot = new Robot();
        robot.setAutoDelay(40);
        int fehler = 0;

        World w = new World(400, 300);
        Zaehler links = new Zaehler(100, 100);
        Zaehler rechts = new Zaehler(300, 200);
        Thread.sleep(800);
        JFrame f = rahmen();
        fehler += pruefe("100 %", robot, f, links, rechts, a[0] + "/fenster100.png");

        SwingUtilities.invokeAndWait(() -> f.setSize(1000, 760));
        Thread.sleep(800);
        fehler += pruefe("vergrößert", robot, f, links, rechts, a[0] + "/fenster-gross.png");

        SwingUtilities.invokeAndWait(() -> f.setSize(300, 300));
        Thread.sleep(800);
        fehler += pruefe("verkleinert", robot, f, links, rechts, a[0] + "/fenster-klein.png");

        // große Welt auf kleinem Bildschirm (Xvfb 1024 × 768)
        SwingUtilities.invokeAndWait(f::dispose);
        Thread.sleep(300);
        World gross = new World(1200, 720);
        Zaehler weit = new Zaehler(1100, 650);
        Zaehler nah = new Zaehler(100, 100);
        Thread.sleep(800);
        JFrame g = rahmen();
        System.out.println("große Welt: Fenster " + g.getWidth() + " × " + g.getHeight());
        if (g.getWidth() > 1024 || g.getHeight() > 768) { System.out.println("FEHLER: Fenster größer als Bildschirm"); fehler++; }
        fehler += pruefe("große Welt", robot, g, nah, weit, a[0] + "/fenster-grosseWelt.png");
        System.out.println(fehler == 0 ? "SKALIERUNG OK" : fehler + " FEHLER");
        System.exit(fehler);
    }

    /** Der Text der Mausanzeige in der Bedienleiste. */
    static String mausAnzeige(JFrame f) {
        java.util.ArrayDeque<Component> offen = new java.util.ArrayDeque<>(java.util.List.of(f.getContentPane()));
        while (!offen.isEmpty()) {
            Component c = offen.pop();
            if (c instanceof JLabel l && l.getText().startsWith("Maus")) {
                return l.getText();
            }
            if (c instanceof Container k) {
                offen.addAll(java.util.List.of(k.getComponents()));
            }
        }
        return "(keine Mausanzeige)";
    }

    static JFrame rahmen() {
        for (Window w : Window.getWindows()) if (w.isShowing() && w instanceof JFrame jf) return jf;
        throw new IllegalStateException("kein Fenster");
    }

    /** Bildschirmpunkt zu einem Weltpunkt, nach derselben Regel wie die Zeichenfläche. */
    static Point bildschirm(JFrame f, World w, double x, double y) {
        Component view = ((BorderLayout) f.getContentPane().getLayout()).getLayoutComponent(BorderLayout.CENTER);
        double fit = Math.min(view.getWidth() / (double) w.getWidth(), view.getHeight() / (double) w.getHeight());
        double scale = fit >= 1 && fit < 1.04 ? 1 : fit;
        double ox = Math.max(0, (view.getWidth() - w.getWidth() * scale) / 2);
        double oy = Math.max(0, (view.getHeight() - w.getHeight() * scale) / 2);
        Point p = view.getLocationOnScreen();
        return new Point((int) Math.round(p.x + ox + x * scale), (int) Math.round(p.y + oy + y * scale));
    }

    static int pruefe(String name, Robot robot, JFrame f, Zaehler eins, Zaehler zwei, String bild) throws Exception {
        World w = eins.getWorld();
        int vorherEins = eins.klicks, vorherZwei = zwei.klicks;
        Point p = bildschirm(f, w, eins.getX(), eins.getY());
        robot.mouseMove(p.x, p.y);
        robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
        robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
        Thread.sleep(400);
        double mx = Mouse.getX(), my = Mouse.getY();
        String anzeige = mausAnzeige(f);
        String erwartet = "Maus (" + (int) mx + "|" + (int) my + ")";
        Point q = bildschirm(f, w, zwei.getX(), zwei.getY());
        robot.mouseMove(q.x, q.y);
        robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
        robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
        Thread.sleep(400);
        boolean ok = eins.klicks == vorherEins + 1 && zwei.klicks == vorherZwei + 1
            && Math.abs(mx - eins.getX()) < 3 && Math.abs(my - eins.getY()) < 3 && anzeige.equals(erwartet);
        // Bildschirmfoto des Fensters
        java.awt.Rectangle r = f.getBounds();
        javax.imageio.ImageIO.write(robot.createScreenCapture(r), "png", new java.io.File(bild));
        System.out.printf("%-12s Fenster %4d × %-4d Klicks %d/%d  Maus in der Welt (%.1f|%.1f), erwartet (%.0f|%.0f)  Leiste \"%s\"  %s%n",
            name, f.getWidth(), f.getHeight(), eins.klicks - vorherEins, zwei.klicks - vorherZwei, mx, my, eins.getX(), eins.getY(),
            anzeige, ok ? "ok" : "FEHLER");
        return ok ? 0 : 1;
    }
}
