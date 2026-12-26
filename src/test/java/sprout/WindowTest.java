package sprout;

import java.awt.KeyboardFocusManager;
import java.awt.Point;
import java.awt.Robot;
import java.awt.Window;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

import javax.swing.JFrame;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

/**
 * Fenstertest: Wechselt bei gedrückter Taste das Fenster (wie beim Öffnen des BlueJ-Debuggers), gilt die Taste
 * danach nicht mehr als gedrückt. Braucht eine Anzeige, z. B. {@code xvfb-run java -cp … sprout.WindowTest}.
 */
public class WindowTest {

    public static void main(String[] args) throws Exception {
        World world = new World(400, 300);
        Thread.sleep(800);
        JFrame sprout = null;
        for (Window window : Window.getWindows()) {
            if (window instanceof JFrame frame && frame.isShowing()) {
                sprout = frame;
            }
        }
        Robot robot = new Robot();
        Point origin = sprout.getContentPane().getLocationOnScreen();
        robot.mouseMove(origin.x + 200, origin.y + 100);
        robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
        robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
        Thread.sleep(300);
        robot.keyPress(KeyEvent.VK_RIGHT);
        Thread.sleep(300);
        boolean pressed = Keyboard.isPressed("right");

        JFrame other = new JFrame("Debugger");
        SwingUtilities.invokeAndWait(() -> {
            JTextField field = new JTextField(10);
            other.add(field);
            other.setSize(200, 100);
            other.setVisible(true);
            field.requestFocus();
        });
        Thread.sleep(800);
        boolean switched = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusedWindow() == other;
        boolean released = !Keyboard.isPressed("right");
        robot.keyRelease(KeyEvent.VK_RIGHT);
        System.out.println("gedrückt: " + pressed + ", Fenster gewechselt: " + switched + ", danach losgelassen: " + released);
        boolean ok = pressed && switched && released;
        System.out.println(ok ? "FENSTERWECHSEL OK" : "FENSTERWECHSEL FEHLER");
        System.exit(ok ? 0 : 1);
    }
}
