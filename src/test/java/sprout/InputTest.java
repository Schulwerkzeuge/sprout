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
        // F5 wirkt wie der Knopf „Anhalten“/„Weiter“ und ist für das Programm keine Taste
        w.start();
        Thread.sleep(200);
        robot.keyPress(KeyEvent.VK_F5);
        robot.keyRelease(KeyEvent.VK_F5);
        Thread.sleep(300);
        boolean stoppedByF5 = !w.isRunning();
        robot.keyPress(KeyEvent.VK_F5);
        robot.keyRelease(KeyEvent.VK_F5);
        Thread.sleep(300);
        boolean resumedByF5 = w.isRunning();
        boolean f5Hidden = Keyboard.getLastKey().isEmpty(); // getLastKey() hat "a" oben schon abgeholt
        System.out.println("Klick erkannt: " + clicked + ", Maus auf Rechteck: " + onShape
            + ", Rechteck bewegt bis x=" + r.getX() + ", letzte Taste: \"" + last + "\""
            + ", F5 hält an: " + stoppedByF5 + ", F5 setzt fort: " + resumedByF5 + ", F5 unsichtbar: " + f5Hidden);
        boolean ok = clicked && onShape && r.getX() > 450 && last.equals("a") && stoppedByF5 && resumedByF5 && f5Hidden;
        System.out.println(ok ? "EINGABE OK" : "EINGABE FEHLER");
        System.exit(ok ? 0 : 1);
    }
}
