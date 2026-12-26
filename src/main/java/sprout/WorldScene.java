package sprout;

import java.util.List;

import sprout.spi.Painter;
import sprout.spi.Scene;

/**
 * Die Sicht der Zeichentechnik (Fenster, Bedienleiste, Inspektor) auf eine Welt. Übersetzt Maus, Tastatur und
 * Knöpfe der Bedienleiste in Aufrufe an die Welt; was dabei passiert, entscheidet die Welt selbst.
 */
final class WorldScene implements Scene {

    private final World world;
    /** Wo die Maus zuletzt war; ein Klick zählt an der Stelle, an der die Taste losgelassen wurde. */
    private double mouseX;
    private double mouseY;

    WorldScene(World world) {
        this.world = world;
    }

    // ------------------------------------------------------------------ Zeichnen

    @Override
    public int width() {
        return world.getWidth();
    }

    @Override
    public int height() {
        return world.getHeight();
    }

    @Override
    public String title() {
        return "Sprout";
    }

    @Override
    public int background() {
        return world.backgroundArgb();
    }

    @Override
    public void paint(Painter painter) {
        world.paint(painter);
    }

    @Override
    public Object lock() {
        return World.LOCK;
    }

    // ------------------------------------------------------------------ Maus und Tastatur

    @Override
    public void key(String name, boolean down) {
        // Hat ein Textfeld die Tastatur, sieht der Rest des Programms die Taste nicht (Loslassen schon)
        if (!world.hasTypingFocus() || !down) {
            Keyboard.key(name, down);
        }
        if (down) {
            world.queueKey(name);
        }
    }

    @Override
    public void typed(char character) {
        if (!Character.isISOControl(character)) {
            world.queueTyped(String.valueOf(character));
        }
    }

    @Override
    public void pasted(String text) {
        // Ein Textfeld hat nur eine Zeile: Zeilenumbrüche und Tabulatoren werden zu Leerzeichen
        String singleLine = text.replaceAll("\\R|\t", " ").replaceAll("\\p{Cntrl}", "");
        if (!singleLine.isEmpty()) {
            world.queueTyped(singleLine);
        }
    }

    @Override
    public void inputLost() {
        world.releaseInput();
    }

    @Override
    public void mouseMoved(double x, double y) {
        mouseX = x;
        mouseY = y;
        Mouse.moved(world, x, y);
    }

    @Override
    public void mouseButton(boolean down) {
        boolean wasPressed = Mouse.isPressed();
        Mouse.button(world, down);
        if (wasPressed && !down) {
            world.queueClick(mouseX, mouseY);
        }
    }

    @Override
    public void closed() {
        world.windowClosed();
    }

    // ------------------------------------------------------------------ Bedienleiste

    @Override
    public boolean hasTicker() {
        return world.hasTicker();
    }

    @Override
    public boolean isRunning() {
        return world.isRunning();
    }

    @Override
    public String problem() {
        return world.problem();
    }

    @Override
    public void setRunning(boolean run) {
        if (run) {
            world.start();
        } else {
            // von der Bedienleiste angehalten: auch Klicks und Tasten warten
            world.holdByToolbar();
        }
    }

    @Override
    public void step() {
        world.singleStep();
    }

    @Override
    public void setSlowMotion(boolean slow) {
        world.setSlowMotion(slow);
    }

    // ------------------------------------------------------------------ Inspektor

    @Override
    public Object pick(double x, double y) {
        synchronized (World.LOCK) {
            return world.topmostAt(x, y);
        }
    }

    @Override
    public List<String> describe(Object picked) {
        synchronized (World.LOCK) {
            return Inspector.describe((Shape) picked, world);
        }
    }

    @Override
    public void paintOutlines(Painter painter, Object selected) {
        Inspector.paintOutlines(world, painter, (Shape) selected);
    }
}
