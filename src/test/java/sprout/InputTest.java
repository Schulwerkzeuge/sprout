package sprout;

import java.awt.Robot;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

/** Prüft Tastatur und Maus im echten Fenster mit java.awt.Robot (braucht eine Anzeige, z. B. Xvfb). */
public final class InputTest {

    public static void main(String[] args) throws Exception {
        World w = new World(800, 600);
        Rectangle r = new Rectangle(400, 300, 50, 50);
        Robot robot = new Robot();
        robot.setAutoDelay(20);
        Thread.sleep(800);
        robot.mouseMove(112 + 400, 84 + 300);
        robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
        robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
        Thread.sleep(200);
        boolean clicked = Mouse.wasClicked();
        boolean onShape = r.contains(Mouse.getX(), Mouse.getY());
        robot.keyPress(KeyEvent.VK_RIGHT);
        long end = System.currentTimeMillis() + 500;
        while (System.currentTimeMillis() < end) {
            if (Keyboard.isPressed("right")) {
                r.moveBy(5, 0);
            }
            World.pause(20);
        }
        robot.keyRelease(KeyEvent.VK_RIGHT);
        robot.keyPress(KeyEvent.VK_A);
        robot.keyRelease(KeyEvent.VK_A);
        Thread.sleep(200);
        String last = Keyboard.getLastKey();
        System.out.println("Klick erkannt: " + clicked + ", Maus auf Rechteck: " + onShape
            + ", Rechteck bewegt bis x=" + r.getX() + ", letzte Taste: \"" + last + "\"");
        boolean ok = clicked && onShape && r.getX() > 450 && last.equals("a");
        System.out.println(ok ? "EINGABE OK" : "EINGABE FEHLER");
        System.exit(ok ? 0 : 1);
    }
}
