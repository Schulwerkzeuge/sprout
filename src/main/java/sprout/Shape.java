package sprout;

import java.util.ArrayList;
import java.util.List;

import sprout.Geometry.Part;
import sprout.Geometry.Transform;
import sprout.spi.Painter;

/**
 * Die gemeinsame Oberklasse aller Figuren. Jede Figur wird über ihren Mittelpunkt positioniert
 * und erscheint beim Erzeugen automatisch in der aktiven Welt. Positive Winkel drehen im Uhrzeigersinn.
 *
 * <p>Liegt eine Figur in einer {@link Group}, beziehen sich ihre Koordinaten auf den Mittelpunkt der Gruppe.</p>
 */
public abstract class Shape {

    private static final String EXPLAIN_NOT_FINITE =
        "NaN (keine Zahl) und Infinity (unendlich) entstehen z. B. beim Teilen durch 0 oder bei Math.sqrt(-1).";

    private double x;
    private double y;
    private double rotation;
    private double scale = 1;
    // Farben als Text, so wie sie angegeben wurden: Im Inspektor von BlueJ steht dann color = "orange"
    // statt einer ARGB-Zahl. Den Zahlenwert liefern color() und borderColor() (zwischengespeichert).
    private String color;
    private String borderColor = "none";
    private boolean visible = true;
    private World world;
    private Group parent;
    private long addedAtTick;
    /**
     * Erst am Ende des Konstruktors der fertigen Figur wahr. Vorher ist die Figur zwar schon in der Welt
     * eingetragen, wird aber weder gezeichnet noch getroffen noch vom Takt erfasst – sonst könnte der
     * Takt-Thread eine halb gebaute Figur sehen (z. B. eine Gruppe ohne Teileliste).
     */
    private volatile boolean ready;
    /**
     * Der Thread, der die Figur erzeugt hat; solange er noch in ihrem Konstruktor steckt, bekommt sie weder
     * update() noch Ereignisse. Danach null (siehe isConstructing).
     */
    private volatile Thread creator = Thread.currentThread();

    /** Nur innerhalb der Bibliothek: eigene Figuren erben von einer der fertigen Figuren. */
    Shape(double x, double y, String defaultColor) {
        checkPoint(x, y);
        World activeWorld = World.active();
        synchronized (World.LOCK) {
            this.x = x;
            this.y = y;
            this.color = defaultColor;
            this.world = activeWorld;
            this.addedAtTick = activeWorld.tickCount();
            activeWorld.addTop(this);
        }
    }

    static double centerX() {
        return World.active().getWidth() / 2.0;
    }

    static double centerY() {
        return World.active().getHeight() / 2.0;
    }

    // ------------------------------------------------------------------
    // Bewegen

    /** Der Auftrag verschiebt die Figur um dx nach rechts und dy nach unten. */
    public void moveBy(double dx, double dy) {
        synchronized (World.LOCK) {
            place(x + dx, y + dy);
        }
    }

    /** Der Auftrag setzt den Mittelpunkt der Figur auf (x|y). */
    public void moveTo(double x, double y) {
        synchronized (World.LOCK) {
            place(x, y);
        }
    }

    /**
     * Der Auftrag bewegt die Figur um die angegebene Strecke in ihre Blickrichtung.
     * Die Blickrichtung ist der Drehwinkel: 0 ist rechts, 90 unten, 180 links, 270 oben.
     */
    public void forward(double distance) {
        synchronized (World.LOCK) {
            double radians = Math.toRadians(rotation);
            place(x + distance * Math.cos(radians), y + distance * Math.sin(radians));
        }
    }

    /** Der Auftrag dreht die Figur um ihren Mittelpunkt nach links, also gegen den Uhrzeigersinn. */
    public void turnLeft(double degrees) {
        synchronized (World.LOCK) {
            rotation = normalize(rotation - degrees);
        }
    }

    /** Der Auftrag dreht die Figur um ihren Mittelpunkt nach rechts, also im Uhrzeigersinn. */
    public void turnRight(double degrees) {
        synchronized (World.LOCK) {
            rotation = normalize(rotation + degrees);
        }
    }

    /** Der Auftrag setzt den Drehwinkel und damit die Blickrichtung (0 rechts, 90 unten, 180 links, 270 oben). */
    public void rotateTo(double degrees) {
        synchronized (World.LOCK) {
            rotation = normalize(degrees);
        }
    }

    private void place(double nx, double ny) {
        checkPoint(nx, ny);
        double oldX = x;
        double oldY = y;
        x = nx;
        y = ny;
        moved(oldX, oldY);
    }

    /** Wird nach jeder Ortsänderung unter der Sperre aufgerufen; der Stift zeichnet hier seine Spur. */
    void moved(double oldX, double oldY) {
    }

    // ------------------------------------------------------------------
    // Aussehen

    /** Der Auftrag setzt die Füllfarbe, z. B. "red", "darkgreen" oder "#FF8800". "none" bedeutet keine Füllung. */
    public void setColor(String color) {
        String checked = Colors.checked(color);
        synchronized (World.LOCK) {
            this.color = checked;
        }
    }

    /** Der Auftrag setzt die Füllfarbe aus Rot-, Grün- und Blauanteil (je 0 bis 255). */
    public void setColor(int red, int green, int blue) {
        String text = Colors.rgbText(red, green, blue);
        synchronized (World.LOCK) {
            this.color = text;
        }
    }

    /** Der Auftrag setzt die Randfarbe. Standard ist "none", also kein Rand. */
    public void setBorderColor(String color) {
        String checked = Colors.checked(color);
        synchronized (World.LOCK) {
            this.borderColor = checked;
        }
    }

    /** Der Auftrag macht die Figur sichtbar oder unsichtbar. Unsichtbare Figuren berühren nichts. */
    public void setVisible(boolean visible) {
        synchronized (World.LOCK) {
            this.visible = visible;
        }
    }

    /** Der Auftrag vergrößert die Figur um den Faktor (2 = doppelt so groß, 0.5 = halb so groß). */
    public void scale(double factor) {
        checkPositive("Der Faktor", factor);
        synchronized (World.LOCK) {
            scale *= factor;
        }
    }

    // ------------------------------------------------------------------
    // Abfragen

    /** Die Anfrage liefert die x-Koordinate des Mittelpunkts. */
    public double getX() {
        synchronized (World.LOCK) {
            return x;
        }
    }

    /** Die Anfrage liefert die y-Koordinate des Mittelpunkts. */
    public double getY() {
        synchronized (World.LOCK) {
            return y;
        }
    }

    /** Die Anfrage liefert den Drehwinkel und damit die Blickrichtung in Grad (0 bis unter 360). */
    public double getRotation() {
        synchronized (World.LOCK) {
            return rotation;
        }
    }

    /** Die Anfrage liefert, ob die Figur sichtbar ist. */
    public boolean isVisible() {
        synchronized (World.LOCK) {
            return visible;
        }
    }

    /** Die Anfrage liefert die Welt, in der die Figur liegt, oder null, wenn sie entfernt wurde. */
    public World getWorld() {
        synchronized (World.LOCK) {
            return world;
        }
    }

    // ------------------------------------------------------------------
    // Beziehungen

    /**
     * Die Anfrage liefert, ob sich diese Figur und die andere berühren oder überlappen.
     * Unsichtbare oder entfernte Figuren berühren nichts.
     */
    public boolean touches(Shape other) {
        if (other == null) {
            throw new IllegalArgumentException("touches(null): Es wurde keine Figur übergeben.");
        }
        if (other == this) {
            return false;
        }
        synchronized (World.LOCK) {
            if (!present() || !other.present() || world != other.world) {
                return false;
            }
            return Geometry.touches(outline(), other.outline());
        }
    }

    /** Die Anfrage liefert, ob der Punkt (x|y) der Welt in der Figur liegt, z. B. für Mausklicks. */
    public boolean contains(double x, double y) {
        synchronized (World.LOCK) {
            return present() && Geometry.contains(outline(), x, y);
        }
    }

    // ------------------------------------------------------------------
    // Takt und Entfernen

    /*
     * Die drei Ereignis-Aufträge sind protected: Sie erscheinen nicht im Kontextmenü von BlueJ, weil man
     * sie nicht selbst aufrufen soll – die Welt ruft sie auf. Eigene Unterklassen überschreiben sie mit
     * public, z. B. public void update() { ... }.
     */

    /**
     * Der Auftrag wird von der Welt nach start() bei jedem Takt aufgerufen. Er tut zunächst nichts;
     * eigene Unterklassen überschreiben ihn mit {@code public void update()}, damit sich ihre Figuren
     * selbstständig verhalten.
     */
    protected void update() {
    }

    /**
     * Der Auftrag wird aufgerufen, wenn die Figur angeklickt wurde, auch ohne start(). Er tut zunächst
     * nichts; eigene Unterklassen überschreiben ihn mit {@code public void onClick()}. Liegt die Figur in
     * einer Gruppe, erhält den Klick die innerste Figur, die onClick überschreibt, sonst die Gruppe.
     */
    protected void onClick() {
    }

    /**
     * Der Auftrag wird bei jedem Tastendruck aufgerufen, auch ohne start(). key ist der Name der Taste wie
     * bei Keyboard, z. B. "left" oder "a". Er tut zunächst nichts; eigene Unterklassen überschreiben ihn
     * mit {@code public void onKey(String key)}.
     */
    protected void onKey(String key) {
    }

    /** Der Auftrag entfernt die Figur aus ihrer Welt bzw. Gruppe. Danach ist sie nicht mehr zu sehen. */
    public void remove() {
        synchronized (World.LOCK) {
            if (parent != null) {
                parent.removePart(this);
            } else if (world != null) {
                world.removeTop(this);
            }
            detach();
        }
    }

    // ------------------------------------------------------------------
    // Intern

    /** Zeichnet die Figur im eigenen Koordinatensystem (Mittelpunkt im Ursprung). */
    abstract void paintShape(Painter painter);

    /** Fügt den Umriss der Figur in Weltkoordinaten hinzu. */
    abstract void addOutline(Transform toWorld, List<Part> out);

    /** Die Füllfarbe als ARGB-Zahl, zum Zeichnen. */
    final int color() {
        return Colors.value(color);
    }

    /** Die Randfarbe als ARGB-Zahl, zum Zeichnen. */
    final int borderColor() {
        return Colors.value(borderColor);
    }

    /** Die Füllfarbe als Text, wie angegeben (für den Inspektor). */
    final String colorText() {
        return color;
    }

    /** Erwartet eine schon geprüfte Farbe. */
    final void setColorRaw(String checkedColor) {
        color = checkedColor;
    }

    /** Erwartet eine schon geprüfte Farbe. */
    final void setBorderColorRaw(String checkedColor) {
        borderColor = checkedColor;
    }

    final double scaleRaw() {
        return scale;
    }

    final double xRaw() {
        return x;
    }

    final double yRaw() {
        return y;
    }

    /** Zusätzliche Angaben für den Inspektor, z. B. "Radius = 40". */
    void describeSize(List<String> lines) {
    }

    final long addedAtTick() {
        return addedAtTick;
    }

    final Group parent() {
        return parent;
    }

    final void attachTo(Group group) {
        parent = group;
        world = group.getWorldRaw();
    }

    final World getWorldRaw() {
        return world;
    }

    /** Entfernt die Verbindung zur Welt (die Listen der Welt/Gruppe ändert der Aufrufer). */
    void detach() {
        world = null;
        parent = null;
    }

    final void detachFromParentOnly() {
        parent = null;
    }

    /** Intern: am Ende jedes Konstruktors der fertigen Figuren aufgerufen. */
    final void ready() {
        ready = true;
    }

    final boolean isReady() {
        return ready;
    }

    /**
     * Steckt der erzeugende Thread noch im Konstruktor dieser Figur (oder einer Oberklasse)? Dann bekommt sie
     * weder update() noch Ereignisse, denn die Attribute einer eigenen Unterklasse könnten noch fehlen. Sprout
     * kann das nur an der Aufruffolge des Threads erkennen. Das Nachsehen ist langsam; ist der Konstruktor einmal
     * fertig, entfällt es, weil creator dann null ist.
     */
    final boolean isConstructing() {
        if (!ready) {
            return true;
        }
        Thread thread = creator;
        if (thread == null) {
            return false;
        }
        if (thread != Thread.currentThread() && thread.isAlive() && isInConstructor(thread)) {
            return true;
        }
        creator = null;
        return false;
    }

    /** Ob der Thread gerade einen Konstruktor dieser Klasse oder einer Oberklasse ausführt. */
    private boolean isInConstructor(Thread thread) {
        for (StackTraceElement call : thread.getStackTrace()) {
            if (!call.getMethodName().equals("<init>")) {
                continue;
            }
            for (Class<?> type = getClass(); type != Object.class; type = type.getSuperclass()) {
                if (type.getName().equals(call.getClassName())) {
                    return true;
                }
            }
        }
        return false;
    }

    boolean present() {
        if (world == null || !visible || !ready) {
            return false;
        }
        return parent == null || parent.present();
    }

    void paintTree(Painter painter) {
        if (!visible || !ready) {
            return;
        }
        painter.push();
        painter.transform(x, y, rotation, scale);
        paintShape(painter);
        painter.pop();
    }

    void collect(List<Shape> all) {
        if (ready) {
            all.add(this);
        }
    }

    final Transform localTransform() {
        return Transform.of(x, y, rotation, scale);
    }

    final boolean isVisibleRaw() {
        return visible;
    }

    final Transform toWorld() {
        Transform local = localTransform();
        return parent == null ? local : parent.toWorld().then(local);
    }

    final List<Part> outline() {
        List<Part> parts = new ArrayList<>();
        addOutline(toWorld(), parts);
        return parts;
    }

    /** Eine Figur an der Stelle NaN oder unendlich wäre einfach verschwunden; besser gleich sagen, woran es liegt. */
    private static void checkPoint(double x, double y) {
        if (!Double.isFinite(x) || !Double.isFinite(y)) {
            throw new IllegalArgumentException("Die Stelle (" + x + "|" + y + ") gibt es nicht. " + EXPLAIN_NOT_FINITE);
        }
    }

    static void checkPositive(String what, double value) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException(what + " muss eine gewöhnliche Zahl sein, war aber " + value + ". "
                + EXPLAIN_NOT_FINITE);
        }
        if (!(value > 0)) {
            throw new IllegalArgumentException(what + " muss größer als 0 sein, war aber " + value + ".");
        }
    }

    private static double normalize(double degrees) {
        if (!Double.isFinite(degrees)) {
            throw new IllegalArgumentException("Der Winkel muss eine gewöhnliche Zahl sein, war aber " + degrees + ". "
                + EXPLAIN_NOT_FINITE);
        }
        double normalized = degrees % 360;
        if (normalized < 0) {
            normalized += 360;
        }
        // ein winziger negativer Rest (Rundungsfehler) ergibt hier genau 360; das ist dieselbe Richtung wie 0
        return normalized == 360 ? 0 : normalized;
    }

    /** Hilfe für BlueJ und Fehlersuche: z. B. "Circle bei (120.0|80.0)". */
    @Override
    public String toString() {
        return getClass().getSimpleName() + " bei (" + getX() + "|" + getY() + ")";
    }
}
