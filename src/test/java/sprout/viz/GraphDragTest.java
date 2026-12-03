package sprout.viz;

import java.awt.Point;
import java.awt.Robot;
import java.awt.Window;
import java.awt.event.InputEvent;
import javax.swing.JFrame;

import sprout.World;

/** Prüft im echten Fenster: Knoten mit der Maus verschieben, ohne umzuschalten; ein Klick schaltet um. */
public final class GraphDragTest {

    public static void main(String[] args) throws Exception {
        World w = new World(800, 600);
        w.start();
        Object g = Class.forName("Graph").getConstructor().newInstance();
        Class<?> vk = Class.forName("Vertex");
        Object a = vk.getConstructor(String.class).newInstance("A");
        Object b = vk.getConstructor(String.class).newInstance("B");
        g.getClass().getMethod("addVertex", vk).invoke(g, a);
        g.getClass().getMethod("addVertex", vk).invoke(g, b);
        g.getClass().getMethod("addEdge", Class.forName("Edge"))
            .invoke(g, Class.forName("Edge").getConstructor(vk, vk, double.class).newInstance(a, b, 3.0));
        GraphView v = new GraphView(g);
        Thread.sleep(1500);
        JFrame frame = null;
        for (Window win : Window.getWindows()) {
            if (win instanceof JFrame f && f.isShowing()) {
                frame = f;
            }
        }
        Point origin = frame.getContentPane().getLocationOnScreen();
        double[] before = v.positionOf("A").clone();
        int sx = (int) Math.round(origin.x + v.getX() + before[0]);
        int sy = (int) Math.round(origin.y + v.getY() + before[1]);
        Robot r = new Robot();
        r.setAutoDelay(15);
        r.mouseMove(sx, sy);
        r.mousePress(InputEvent.BUTTON1_DOWN_MASK);
        for (int i = 1; i <= 20; i++) {
            r.mouseMove(sx + i * 4, sy + i * 2);
        }
        // kurz stillhalten wie ein Mensch: Der Knoten folgt der Maus im Takt, bei Last ein paar Takte später
        Thread.sleep(150);
        r.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
        Thread.sleep(500);
        double[] after = v.positionOf("A");
        double dx = after[0] - before[0];
        double dy = after[1] - before[1];
        boolean moved = Math.abs(dx - 80) < 6 && Math.abs(dy - 40) < 6;
        boolean notToggled = !v.isShowingDetails();
        r.mouseMove(origin.x + 30, origin.y + 300);
        r.mousePress(InputEvent.BUTTON1_DOWN_MASK);
        r.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
        Thread.sleep(500);
        boolean toggled = v.isShowingDetails();
        System.out.println("verschoben um " + Math.round(dx) + "|" + Math.round(dy) + ", nicht umgeschaltet: " + notToggled
            + ", Klick schaltet um: " + toggled);
        boolean ok = moved && notToggled && toggled;
        System.out.println(ok ? "ZIEHEN OK" : "ZIEHEN FEHLER");
        System.exit(ok ? 0 : 1);
    }
}
