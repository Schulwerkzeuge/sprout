package sprout.java2d;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;

import javax.swing.AbstractAction;
import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.KeyStroke;

import sprout.spi.Scene;

/**
 * Die Bedienleiste unter der Welt: Takt anhalten, Einzelschritt, Zeitlupe, Inspektor; daneben der Zustand des
 * Takts, die Größe der Welt und die Lage der Maus.
 *
 * <p>Die Knöpfe lassen sich auch mit F5 bis F8 bedienen. Mit der Tab-Taste kommt man nicht zu ihnen, weil die
 * Welt Tab als gewöhnliche Taste meldet (z. B. für Spiele); die Funktionstasten kennt Sprout dagegen nicht als
 * Tastennamen, sie kommen also nie einem Programm der Lernenden in die Quere.</p>
 */
final class Toolbar extends JPanel {

    /** Abstand zwischen den Bedienelementen und zwischen zwei Zeilen der Leiste. */
    private static final int GAP = 6;
    private static final int ROW_GAP = 3;
    /** Zusätzlicher Abstand vor Größe und Mausangabe, damit sie sich vom Zustand des Takts abheben. */
    private static final int LABEL_SPACING = 8;
    private static final float FONT_SIZE = 12f;
    private static final Color TEXT_COLOR = new Color(0x546e7a);
    private static final Color PROBLEM_COLOR = new Color(0xb71c1c);
    private static final Color LINE_COLOR = new Color(0xcfd8dc);
    /** Die längste Mausangabe; danach richtet sich die feste Breite des Feldes. */
    private static final String WIDEST_MOUSE_TEXT = "Maus (4000|4000)";

    private final Scene scene;
    private final WorldView view;
    private final JButton run = new JButton("Anhalten");
    private final JButton step = new JButton("Einzelschritt");
    private final JToggleButton slow = new JToggleButton("Zeitlupe");
    private final JToggleButton inspect = new JToggleButton("Inspektor");
    /** "Takt läuft", "Takt angehalten" usw. oder in Rot, dass ein Fehler aufgetreten ist. */
    private final JLabel status = new JLabel();
    /** Größe der Welt und, falls verkleinert oder vergrößert, der Maßstab der Anzeige. */
    private final JLabel size = new JLabel();
    /** Wo die Maus gerade in der Welt ist; leer, wenn sie nicht über der Welt ist. */
    private final JLabel mouse = new JLabel();

    Toolbar(Scene scene, WorldView view) {
        super(new FlowLayout(FlowLayout.LEFT, GAP, ROW_GAP));
        this.scene = scene;
        this.view = view;
        setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, LINE_COLOR));
        addButtons();
        addLabels();
        refresh();
    }

    private void addButtons() {
        for (AbstractButton button : new AbstractButton[] {run, step, slow, inspect}) {
            // nicht fokussierbar, damit Tastendrücke immer bei der Welt ankommen
            button.setFocusable(false);
            button.setFont(button.getFont().deriveFont(FONT_SIZE));
            add(button);
        }
        addShortcut(run, KeyEvent.VK_F5, "Takt anhalten oder fortsetzen");
        addShortcut(step, KeyEvent.VK_F6, "Einen einzelnen Takt ausführen, während der Takt angehalten ist");
        addShortcut(slow, KeyEvent.VK_F7, "Takt auf ein Sechstel verlangsamen");
        addShortcut(inspect, KeyEvent.VK_F8, "Figur anklicken und ihre Attribute ansehen");
        // nach jedem Klick bekommt die Welt die Tastatur zurück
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
    }

    /** Die Funktionstaste wirkt im ganzen Fenster wie ein Klick auf den Knopf; der Tooltip nennt sie. */
    private void addShortcut(AbstractButton button, int keyCode, String description) {
        String name = button.getText();
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(keyCode, 0), name);
        getActionMap().put(name, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (button.isEnabled()) {
                    button.doClick();
                }
            }
        });
        button.setToolTipText(description + " (" + KeyEvent.getKeyText(keyCode) + ")");
    }

    private void addLabels() {
        status.setFont(status.getFont().deriveFont(Font.PLAIN, FONT_SIZE));
        status.setForeground(TEXT_COLOR);
        add(status);

        size.setFont(status.getFont());
        size.setForeground(TEXT_COLOR);
        size.setBorder(BorderFactory.createEmptyBorder(0, LABEL_SPACING, 0, 0));
        size.setToolTipText("Größe der Welt in Pixeln; die Prozentangabe zeigt, wie groß sie gerade angezeigt wird");
        add(size);

        mouse.setFont(status.getFont());
        mouse.setForeground(TEXT_COLOR);
        mouse.setBorder(size.getBorder());
        mouse.setToolTipText("Lage der Maus in der Welt, so wie Mouse.getX() und Mouse.getY() sie liefern");
        // feste Breite für die längste Angabe, damit die Leiste beim Bewegen der Maus nicht springt
        FontMetrics metrics = mouse.getFontMetrics(mouse.getFont());
        Insets padding = mouse.getInsets();
        mouse.setPreferredSize(new Dimension(
            metrics.stringWidth(WIDEST_MOUSE_TEXT) + padding.left + padding.right + 4, metrics.getHeight()));
        add(mouse);
    }

    /**
     * Nie breiter als das Fenster bzw. beim Öffnen als die Welt: Wird es zu eng, bricht die Leiste in eine
     * zweite Zeile um, statt das Fenster zu verbreitern (sonst bliebe neben der Zeichenfläche ein grauer Streifen).
     * Dazu wird hier nachgerechnet, wie FlowLayout die Elemente auf Zeilen verteilt.
     */
    @Override
    public Dimension getPreferredSize() {
        int maxWidth = getWidth() > 0 ? getWidth() : scene.width();
        // der Zustand des Takts wird mit seiner längsten Fassung gerechnet, damit die Leiste nicht springt
        FontMetrics metrics = status.getFontMetrics(status.getFont());
        int statusWidth = Math.max(metrics.stringWidth("Takt läuft langsam"), metrics.stringWidth("Takt angehalten")) + 4;
        statusWidth = Math.max(statusWidth, status.getPreferredSize().width); // eine Fehlermeldung kann länger sein
        int x = GAP;
        int rowHeight = 0;
        int height = ROW_GAP;
        for (Component part : getComponents()) {
            Dimension preferred = part.getPreferredSize();
            int width = part == status ? statusWidth : preferred.width;
            if (x + width + GAP > maxWidth && x > GAP) {
                // passt nicht mehr: neue Zeile
                height += rowHeight + ROW_GAP;
                x = GAP;
                rowHeight = 0;
            }
            x += width + GAP;
            rowHeight = Math.max(rowHeight, preferred.height);
        }
        return new Dimension(maxWidth, height + rowHeight + ROW_GAP + 1);
    }

    /** Wird mit jedem neu gezeichneten Bild aufgerufen; ändert nur, was sich geändert hat. */
    void refresh() {
        boolean ticker = scene.hasTicker();
        boolean running = scene.isRunning();
        run.setEnabled(ticker);
        run.setText(running || !ticker ? "Anhalten" : "Weiter");
        step.setEnabled(ticker && !running);
        slow.setEnabled(ticker);
        String problem = scene.problem();
        String statusText;
        if (problem != null) {
            statusText = problem;
        } else if (!ticker) {
            statusText = "ohne Takt";
        } else if (!running) {
            statusText = "Takt angehalten";
        } else {
            statusText = slow.isSelected() ? "Takt läuft langsam" : "Takt läuft";
        }
        if (!statusText.equals(status.getText())) {
            status.setText(statusText);
            status.setForeground(problem != null ? PROBLEM_COLOR : TEXT_COLOR);
            revalidate();
        }
        String mouseText = view.mouseDescription();
        if (!mouseText.equals(mouse.getText())) {
            mouse.setText(mouseText);
        }
        String sizeText = "Welt " + scene.width() + " × " + scene.height() + view.scaleDescription();
        if (!sizeText.equals(size.getText())) {
            size.setText(sizeText);
            revalidate(); // die Angabe kann breiter werden und die Leiste neu umbrechen
        }
    }
}
