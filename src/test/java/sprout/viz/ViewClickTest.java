package sprout.viz;

import java.awt.Point;
import java.awt.Robot;
import java.awt.Window;
import java.awt.event.InputEvent;
import javax.swing.JFrame;

import sprout.World;

/** Prüft im echten Fenster: Ein Klick schaltet eine Ansicht um, auch ohne laufenden Takt (wie in BlueJ). */
public final class ViewClickTest {

    public static void main(String[] args) throws Exception {
        new World(600, 300);
        java.util.ArrayList<String> liste = new java.util.ArrayList<>(java.util.List.of("a", "b", "c"));
        ListView v = new ListView(liste, 300, 150);
        Thread.sleep(1200);
        JFrame frame = null;
        for (Window w : Window.getWindows()) {
            if (w instanceof JFrame f && f.isShowing()) {
                frame = f;
            }
        }
        Point o = frame.getContentPane().getLocationOnScreen();
        Robot r = new Robot();
        r.setAutoDelay(30);
        // auf den ersten Kasten der Liste klicken (Mitte der Ansicht ist der mittlere Kasten)
        r.mouseMove(o.x + 300, o.y + 150);
        r.mousePress(InputEvent.BUTTON1_DOWN_MASK);
        r.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
        Thread.sleep(400);
        boolean first = v.isShowingDetails();
        r.mousePress(InputEvent.BUTTON1_DOWN_MASK);
        r.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
        Thread.sleep(400);
        boolean second = v.isShowingDetails();
        r.mouseMove(o.x + 20, o.y + 280);
        r.mousePress(InputEvent.BUTTON1_DOWN_MASK);
        r.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
        Thread.sleep(400);
        boolean outside = v.isShowingDetails();
        System.out.println("erster Klick: " + first + ", zweiter: " + second + ", daneben: " + outside);
        boolean ok = first && !second && !outside;
        System.out.println(ok ? "KLICK OK" : "KLICK FEHLER");
        System.exit(ok ? 0 : 1);
    }
}
