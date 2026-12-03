package sprout;

import java.util.ArrayList;
import java.util.List;

import sprout.Geometry.Part;
import sprout.Geometry.Transform;
import sprout.spi.Painter;

/**
 * Eine Gruppe fasst mehrere Figuren zu einer neuen Figur zusammen. Die Koordinaten der Teile
 * beziehen sich auf den Mittelpunkt der Gruppe: Ein Teil bei (0|-50) liegt 50 Pixel über ihm.
 * Wird die Gruppe bewegt, gedreht oder vergrößert, geschieht das mit allen Teilen gemeinsam.
 */
public class Group extends Shape {

    private final List<Shape> parts = new ArrayList<>();

    /** Der Konstruktor erzeugt eine leere Gruppe in der Mitte der Welt. */
    public Group() {
        this(centerX(), centerY());
    }

    /** Der Konstruktor erzeugt eine leere Gruppe mit Mittelpunkt (x|y). */
    public Group(double x, double y) {
        super(x, y, "none");
        ready();
    }

    /**
     * Der Auftrag nimmt eine Figur in die Gruppe auf. Ihre Koordinaten gelten ab jetzt relativ zum
     * Mittelpunkt der Gruppe. Liegt die Figur schon in einer anderen Gruppe, wechselt sie hierher.
     */
    public void add(Shape shape) {
        if (shape == null) {
            throw new IllegalArgumentException("add(null): Es wurde keine Figur übergeben.");
        }
        synchronized (World.LOCK) {
            if (shape == this) {
                throw new IllegalArgumentException("Eine Gruppe kann sich nicht selbst enthalten.");
            }
            for (Group g = this; g != null; g = g.parent()) {
                if (g == shape) {
                    throw new IllegalArgumentException("Diese Gruppe liegt selbst in der Figur, die aufgenommen werden soll. "
                        + "Gruppen dürfen sich nicht gegenseitig enthalten.");
                }
            }
            if (shape.getWorldRaw() == null) {
                throw new IllegalArgumentException("Die Figur wurde schon entfernt und kann nicht mehr aufgenommen werden.");
            }
            if (getWorldRaw() != null && shape.getWorldRaw() != getWorldRaw()) {
                throw new IllegalArgumentException("Die Figur liegt in einer anderen Welt als die Gruppe.");
            }
            if (shape.parent() == this) {
                return;
            }
            if (shape.parent() != null) {
                shape.parent().parts.remove(shape);
            } else {
                shape.getWorldRaw().removeTop(shape);
            }
            parts.add(shape);
            shape.attachTo(this);
        }
    }

    /** Der Auftrag entfernt die Figur aus der Gruppe; sie ist danach nicht mehr zu sehen. */
    public void remove(Shape shape) {
        synchronized (World.LOCK) {
            if (shape != null && shape.parent() == this) {
                shape.remove();
            }
        }
    }

    /** Die Anfrage liefert die Anzahl der Figuren in der Gruppe. */
    public int size() {
        synchronized (World.LOCK) {
            return parts.size();
        }
    }

    /** Der Auftrag färbt alle Figuren der Gruppe ein. */
    @Override
    public void setColor(String color) {
        String checked = Colors.checked(color);
        synchronized (World.LOCK) {
            recolor(checked, false);
        }
    }

    /** Der Auftrag färbt alle Figuren der Gruppe ein (Rot, Grün, Blau je 0 bis 255). */
    @Override
    public void setColor(int red, int green, int blue) {
        String text = Colors.rgbText(red, green, blue);
        synchronized (World.LOCK) {
            recolor(text, false);
        }
    }

    /** Der Auftrag setzt die Randfarbe aller Figuren der Gruppe. */
    @Override
    public void setBorderColor(String color) {
        String checked = Colors.checked(color);
        synchronized (World.LOCK) {
            recolor(checked, true);
        }
    }

    private void recolor(String checkedColor, boolean border) {
        for (Shape part : parts) {
            if (part instanceof Group group) {
                group.recolor(checkedColor, border);
            } else if (border) {
                part.setBorderColorRaw(checkedColor);
            } else {
                part.setColorRaw(checkedColor);
            }
        }
    }

    void removePart(Shape shape) {
        parts.remove(shape);
    }

    @Override
    void detach() {
        for (Shape part : parts) {
            part.detachFromParentOnly();
            part.detach();
        }
        parts.clear();
        super.detach();
    }

    @Override
    void paintShape(Painter painter) {
        for (Shape part : parts) {
            part.paintTree(painter);
        }
    }

    @Override
    void addOutline(Transform toWorld, List<Part> out) {
        for (Shape part : parts) {
            if (part.isVisibleRaw()) {
                part.addOutline(toWorld.then(part.localTransform()), out);
            }
        }
    }

    @Override
    void describeSize(List<String> lines) {
        lines.add("Teile = " + parts.size());
    }

    /** Die innerste sichtbare Figur unter dem Punkt (Weltkoordinaten); die Gruppe selbst, wenn kein Teil getroffen ist. */
    Shape innermostAt(double x, double y) {
        for (int i = parts.size() - 1; i >= 0; i--) {
            Shape part = parts.get(i);
            if (part.contains(x, y)) {
                return part instanceof Group g ? g.innermostAt(x, y) : part;
            }
        }
        return this;
    }

    @Override
    void collect(List<Shape> all) {
        if (!isReady()) {
            return;
        }
        all.add(this);
        for (Shape part : parts) {
            part.collect(all);
        }
    }
}
