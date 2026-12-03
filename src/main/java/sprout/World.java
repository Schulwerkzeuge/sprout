package sprout;

import java.util.ArrayList;
import java.util.List;

import sprout.spi.Backend;
import sprout.spi.Painter;
import sprout.spi.Scene;

/**
 * Die Welt ist die Zeichenfläche, auf der alle Figuren liegen. Der Ursprung (0|0) ist oben links,
 * x wächst nach rechts und y nach unten.
 *
 * <p>In Stufe 1 muss keine Welt erzeugt werden: Die erste Figur öffnet automatisch eine Welt mit
 * 800 × 600 Pixeln. Wer eine eigene Größe möchte, erzeugt vorher selbst eine Welt. Eine neu
 * erzeugte Welt wird zur aktiven Welt, und neue Figuren erscheinen dort.</p>
 *
 * <p>Ab Stufe 2 übernimmt die Welt den Takt: Nach {@link #start()} ruft sie in festem Takt bei
 * allen Figuren {@code update()} auf.</p>
 */
public class World {

    /** Eine Sperre für die ganze Bibliothek: Jede einzelne Änderung und jedes Bild sperren sie kurz. */
    static final Object LOCK = new Object();

    /**
     * Code der Lernenden (update, onClick, onKey) läuft nie gleichzeitig in zwei Threads: Takt-Thread und
     * Ereignis-Thread wechseln sich über diese Sperre ab. Das Zeichnen braucht sie nicht.
     */
    static final Object STUDENT = new Object();

    private static World active;
    private static Backend backend;

    /** Merkt sich, ob der aktuelle Thread gerade update() ausführt. */
    private static final ThreadLocal<Shape> IN_UPDATE = new ThreadLocal<>();
    private static final int DEFAULT_WIDTH = 800;
    private static final int DEFAULT_HEIGHT = 600;
    private static final int MIN_SIZE = 100;
    private static final int MAX_SIZE = 4000;
    private static final int DEFAULT_STEPS_PER_SECOND = 60;
    private static final int MAX_STEPS_PER_SECOND = 240;
    /** Kommen mehr Klicks und Tasten auf einmal, als das Programm abarbeitet, gehen die übrigen verloren. */
    private static final int MAX_WAITING_EVENTS = 200;
    /** So oft schaut der Ereignis-Thread spätestens nach, ob er weiterarbeiten muss (z. B. nach stop()). */
    private static final long EVENT_CHECK_MILLIS = 200;
    /** Zeitlupe: Der Takt läuft mit einem Sechstel der eingestellten Geschwindigkeit. */
    private static final int SLOW_MOTION_FACTOR = 6;
    private static final long NANOS_PER_SECOND = 1_000_000_000L;
    private static final long NANOS_PER_MILLI = 1_000_000L;
    /** Liegt der Takt weiter als eine Viertelsekunde zurück, holt er nicht auf, sondern setzt neu an. */
    private static final long MAX_LAG_NANOS = 250_000_000L;

    private final int width;
    private final int height;
    private String background = "white"; // als Text, damit der Inspektor ihn lesbar zeigt
    private final List<Shape> shapes = new ArrayList<>();
    private final List<double[]> trace = new ArrayList<>();
    private final List<Integer> traceColors = new ArrayList<>();

    private int stepsPerSecond = DEFAULT_STEPS_PER_SECOND;
    private volatile boolean running;
    private Thread ticker;
    private long tick;
    private boolean started;
    private volatile boolean slowMotion;
    private final List<Object[]> events = new ArrayList<>();
    private Shape updating;
    /** Mit der Bedienleiste angehalten: Ereignisse warten bis „Weiter“ oder „Einzelschritt“. */
    private volatile boolean heldByToolbar;
    /** Das Fenster ist zu; neue Figuren kommen dann in eine neue Welt. */
    private volatile boolean closed;
    private Thread eventThread;
    /** Das Textfeld, das gerade die Tastatur hat, oder null. */
    private TextField focus;

    /** Der Konstruktor erzeugt eine Welt mit 800 × 600 Pixeln und macht sie zur aktiven Welt. */
    public World() {
        this(DEFAULT_WIDTH, DEFAULT_HEIGHT);
    }

    /**
     * Der Konstruktor erzeugt eine Welt mit der angegebenen Größe in Pixeln und macht sie zur aktiven Welt.
     * Breite und Höhe müssen zwischen 100 und 4000 liegen.
     */
    public World(int width, int height) {
        if (width < MIN_SIZE || height < MIN_SIZE || width > MAX_SIZE || height > MAX_SIZE) {
            throw new IllegalArgumentException("Eine Welt muss zwischen 100 und 4000 Pixel breit und hoch sein, "
                + "angegeben war " + width + " × " + height + ".");
        }
        if (Thread.holdsLock(LOCK)) {
            throw new IllegalStateException("Eine neue Welt kann nicht innerhalb von update() erzeugt werden. "
                + "Erzeuge alle Welten vor start().");
        }
        this.width = width;
        this.height = height;
        synchronized (LOCK) {
            active = this;
        }
        backend().open(new SceneView());
    }

    // ------------------------------------------------------------------
    // Für Lernende

    /**
     * Der Auftrag hält das Programm für die angegebene Zahl von Millisekunden an.
     * So werden Bewegungen in einer Schleife sichtbar. Innerhalb von update() ist pause() nicht erlaubt,
     * weil die Welt update() dort ohnehin im Takt aufruft.
     */
    public static void pause(int millis) {
        Shape inUpdate = IN_UPDATE.get();
        if (inUpdate != null) {
            throw new IllegalStateException("World.pause() darf nicht in update(), onClick() oder onKey() aufgerufen werden (Klasse "
                + inUpdate.getClass().getSimpleName() + "). Die Welt ruft update() bereits regelmäßig auf, "
                + "etwa 60-mal pro Sekunde. Für eine langsamere Bewegung: kleinere Schritte in update() "
                + "oder setSpeed() der Welt verringern.");
        }
        if (millis < 0) {
            throw new IllegalArgumentException("Die Pause muss mindestens 0 Millisekunden lang sein, war aber " + millis + ".");
        }
        active();
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Die Anfrage liefert die aktive Welt, also die zuletzt erzeugte. Gibt es noch keine,
     * wird eine mit 800 × 600 Pixeln geöffnet. Beispiel: World.getActive().setBackground("black");
     */
    public static World getActive() {
        return active();
    }

    /** Der Auftrag setzt die Hintergrundfarbe, z. B. "white", "black" oder "#203040". */
    public void setBackground(String color) {
        String checked = Colors.checked(color);
        synchronized (LOCK) {
            background = checked;
        }
    }

    /** Der Auftrag setzt die Hintergrundfarbe aus Rot-, Grün- und Blauanteil (je 0 bis 255). */
    public void setBackground(int red, int green, int blue) {
        String text = Colors.rgbText(red, green, blue);
        synchronized (LOCK) {
            background = text;
        }
    }

    /** Die Anfrage liefert die Breite der Welt in Pixeln. */
    public int getWidth() {
        return width;
    }

    /** Die Anfrage liefert die Höhe der Welt in Pixeln. */
    public int getHeight() {
        return height;
    }

    /** Der Auftrag entfernt alle Figuren und alle Linien der Stifte. */
    public void clear() {
        synchronized (LOCK) {
            for (Shape shape : new ArrayList<>(shapes)) {
                shape.detach();
            }
            shapes.clear();
            trace.clear();
            traceColors.clear();
        }
    }

    /**
     * Der Auftrag startet den Takt: Die Welt ruft nun regelmäßig update() bei allen Figuren auf.
     * Klicks (onClick) und Tastendrücke (onKey) meldet die Welt auch ohne Takt.
     */
    public void start() {
        synchronized (LOCK) {
            heldByToolbar = false;
            if (running) {
                return;
            }
            started = true;
            running = true;
            ticker = new Ticker();
            ticker.start();
        }
    }

    /**
     * Der Auftrag hält den Takt an. Die Figuren bleiben stehen, bis start() erneut aufgerufen wird;
     * Klicks und Tasten werden weiter gemeldet (z. B. für einen Knopf „Neues Spiel“).
     */
    public void stop() {
        running = false;
        wakeEvents();
    }

    /** Die Anfrage liefert, ob der Takt läuft. */
    public boolean isRunning() {
        return running;
    }

    /** Der Auftrag legt fest, wie oft pro Sekunde update() aufgerufen wird (1 bis 240, Standard 60). */
    public void setSpeed(int stepsPerSecond) {
        if (stepsPerSecond < 1 || stepsPerSecond > MAX_STEPS_PER_SECOND) {
            throw new IllegalArgumentException("Die Geschwindigkeit muss zwischen 1 und 240 Schritten pro Sekunde liegen, "
                + "war aber " + stepsPerSecond + ".");
        }
        this.stepsPerSecond = stepsPerSecond;
    }

    // ------------------------------------------------------------------
    // Intern

    /** Die aktive Welt; gibt es noch keine, wird eine mit 800 × 600 Pixeln geöffnet. */
    static World active() {
        World world;
        synchronized (LOCK) {
            world = active;
        }
        if (world == null) {
            // außerhalb der Sperre erzeugen: das Öffnen des Fensters wartet auf den Zeichen-Thread
            synchronized (World.class) {
                synchronized (LOCK) {
                    world = active;
                }
                if (world == null) {
                    world = new World();
                }
            }
        }
        return world;
    }

    static Backend backend() {
        synchronized (World.class) {
            if (backend == null) {
                String name = System.getProperty("sprout.backend", "java2d");
                String cls = name.equals("java2d") ? "sprout.java2d.Java2DBackend" : name;
                try {
                    backend = (Backend) Class.forName(cls).getDeclaredConstructor().newInstance();
                } catch (ReflectiveOperationException | LinkageError e) {
                    throw new IllegalStateException("Die Zeichentechnik \"" + name + "\" wurde nicht gefunden.", e);
                }
            }
            return backend;
        }
    }

    /** Fügt eine Figur oben auf die Welt. Muss unter LOCK aufgerufen werden. */
    void addTop(Shape shape) {
        shapes.add(shape);
    }

    void removeTop(Shape shape) {
        shapes.remove(shape);
    }

    void addTrace(double x1, double y1, double x2, double y2, double lineWidth, int color) {
        synchronized (LOCK) {
            trace.add(new double[] {x1, y1, x2, y2, lineWidth});
            traceColors.add(color);
        }
    }

    long tickCount() {
        return tick;
    }

    /** Für Tests: zeichnet die Welt in eine PNG-Datei. */
    void snapshot(String path) {
        backend().snapshot(new SceneView(), path);
    }

    /** Für Tests: meldet einen Klick bzw. Tastendruck, als käme er vom Fenster. */
    void queueClick(double x, double y) {
        queue(new Object[] {"click", x, y});
    }

    void queueKey(String key) {
        queue(new Object[] {"key", key});
    }

    void queueTyped(char character) {
        queue(new Object[] {"typed", character});
    }

    private void queue(Object[] e) {
        synchronized (events) {
            if (events.size() < MAX_WAITING_EVENTS) {
                events.add(e);
            }
            if (eventThread == null) {
                eventThread = new EventThread();
                eventThread.start();
            }
            events.notifyAll();
        }
    }

    /** Wie „Anhalten“ in der Bedienleiste: Takt aus, Klicks und Tasten warten bis start() oder step(). */
    void holdByToolbar() {
        heldByToolbar = true;
        stop();
    }

    private void wakeEvents() {
        synchronized (events) {
            events.notifyAll();
        }
    }

    /*
     * Hinweis zur Bauweise: Die Threads sind benannte Klassen, und die Methoden der Lernenden werden direkt
     * aufgerufen, nicht über Lambdas. So zeigt die Aufruffolge im BlueJ-Debugger nur wenige, lesbare Zeilen,
     * z. B. Ball.update ← World.deliver ← World.step ← World$Ticker.run.
     */

    /**
     * Der Ereignis-Thread stellt Klicks und Tasten zu, solange kein Takt läuft. Läuft der Takt, übernimmt
     * das der Takt-Thread vor update(); mit der Bedienleiste angehalten, warten die Ereignisse.
     */
    private final class EventThread extends Thread {
        EventThread() {
            super("Sprout-Ereignisse");
            setDaemon(true);
        }

        @Override
        public void run() {
            while (!closed) {
                synchronized (events) {
                    while ((events.isEmpty() || running || heldByToolbar) && !closed) {
                        try {
                            events.wait(EVENT_CHECK_MILLIS);
                        } catch (InterruptedException e) {
                            return;
                        }
                    }
                }
                if (closed) {
                    return;
                }
                synchronized (STUDENT) {
                    if (running || heldByToolbar) {
                        continue; // inzwischen gestartet oder angehalten
                    }
                    try {
                        for (Delivery delivery : collectEvents()) {
                            deliver(delivery);
                        }
                    } catch (RuntimeException | Error e) {
                        report(e, "Fehler beim Bearbeiten eines Klicks oder einer Taste");
                    }
                }
            }
        }
    }

    /** Welchen Auftrag eine Figur bekommt. */
    private enum Message { UPDATE, CLICK, KEY, FIELD_CLICK, FIELD_KEY, FIELD_TYPED }

    /**
     * Eine vorgemerkte Zustellung: welche Figur (receiver) welchen Auftrag (message) bekommt. Je nach
     * Auftrag ist der Tastenname, das getippte Zeichen oder der Klickort belegt.
     */
    private static final class Delivery {
        final Message message;
        final Shape receiver;
        String key;
        char character;
        double clickX;
        double clickY;

        Delivery(Message message, Shape receiver) {
            this.message = message;
            this.receiver = receiver;
        }

        static Delivery key(Message message, Shape receiver, String key) {
            Delivery delivery = new Delivery(message, receiver);
            delivery.key = key;
            return delivery;
        }

        static Delivery typed(TextField receiver, char character) {
            Delivery delivery = new Delivery(Message.FIELD_TYPED, receiver);
            delivery.character = character;
            return delivery;
        }

        static Delivery fieldClick(TextField receiver, double x, double y) {
            Delivery delivery = new Delivery(Message.FIELD_CLICK, receiver);
            delivery.clickX = x;
            delivery.clickY = y;
            return delivery;
        }
    }

    /** Wählt unter der Sperre aus, wer welches Ereignis bekommt; ausgeführt wird danach ohne Sperre. */
    private List<Delivery> collectEvents() {
        List<Object[]> pending;
        synchronized (events) {
            pending = new ArrayList<>(events);
            events.clear();
        }
        List<Delivery> deliveries = new ArrayList<>();
        synchronized (LOCK) {
            for (Object[] e : pending) {
                switch ((String) e[0]) {
                    case "click" -> click((Double) e[1], (Double) e[2], deliveries);
                    case "key" -> key((String) e[1], deliveries);
                    default -> typed((Character) e[1], deliveries);
                }
            }
        }
        return deliveries;
    }

    /**
     * Ein Klick geht an die innerste Figur unter der Maus, die onClick() überschreibt, sonst an ihre Gruppe
     * usw. So bekommt ein Knopf in einer Gruppe seinen Klick, und eine Ampel aus einfachen Kreisen den ihren.
     * Ein Klick auf ein Textfeld gibt ihm die Tastatur, ein Klick daneben nimmt sie ihm wieder.
     */
    private void click(double x, double y, List<Delivery> deliveries) {
        Shape hit = innermostAt(x, y);
        TextField field = null;
        for (Shape shape = hit; shape != null; shape = shape.parent()) {
            if (shape instanceof TextField textField) {
                field = textField;
                break;
            }
        }
        if (field != focus) {
            setFocus(field);
        }
        if (field != null) {
            deliveries.add(Delivery.fieldClick(field, x, y));
        }
        for (Shape shape = hit; shape != null; shape = shape.parent()) {
            if (shape instanceof Button b && !b.isEnabled()) {
                return; // ausgeschalteter Knopf: kein Klick, auch nicht für die Gruppe
            }
            if (overridesOnClick(shape.getClass())) {
                if (!shape.isConstructing()) {
                    deliveries.add(new Delivery(Message.CLICK, shape));
                }
                return;
            }
        }
    }

    /** Tasten gehen an das Textfeld mit der Tastatur, sonst an alle Figuren. */
    private void key(String name, List<Delivery> deliveries) {
        if (focus != null && focus.getWorldRaw() == this && focus.isVisibleRaw()) {
            deliveries.add(Delivery.key(Message.FIELD_KEY, focus, name));
            deliveries.add(Delivery.key(Message.KEY, focus, name));
            return;
        }
        for (Shape shape : allShapes()) {
            if (!shape.isConstructing()) {
                deliveries.add(Delivery.key(Message.KEY, shape, name));
            }
        }
    }

    private void typed(char character, List<Delivery> deliveries) {
        if (focus != null && focus.getWorldRaw() == this) {
            deliveries.add(Delivery.typed(focus, character));
        }
    }

    /** Intern: gibt einem Textfeld die Tastatur (oder niemandem bei null). Unter LOCK aufrufen. */
    void setFocus(TextField field) {
        TextField old = focus;
        focus = field;
        if (old != null) {
            old.focusChanged(false);
        }
        if (field != null) {
            field.focusChanged(true);
        }
    }

    TextField focusRaw() {
        return focus;
    }

    private static final java.util.Map<Class<?>, Boolean> OVERRIDES = new java.util.concurrent.ConcurrentHashMap<>();

    private static boolean overridesOnClick(Class<?> k) {
        return OVERRIDES.computeIfAbsent(k, World::declaresOnClick);
    }

    /** onClick ist in Shape protected; eine Unterklasse darf es public oder protected überschreiben. */
    private static boolean declaresOnClick(Class<?> shapeClass) {
        for (Class<?> k = shapeClass; k != null && k != Shape.class; k = k.getSuperclass()) {
            try {
                k.getDeclaredMethod("onClick");
                return true;
            } catch (NoSuchMethodException e) {
                // weiter in der Oberklasse suchen
            }
        }
        return false;
    }

    /**
     * Führt einen Takt aus: zuerst die Ereignisse, dann update() bei allen Figuren.
     *
     * <p>Unter der Sperre wird nur festgelegt, wer was bekommt. Die Methoden der Lernenden laufen ohne die
     * Sperre; jede einzelne Änderung (moveBy, setColor …) sperrt für sich. So zeichnet das Fenster weiter,
     * auch wenn ein Debugger (z. B. in BlueJ) mitten in update() anhält – genau wie in Stufe 1, wo das
     * Hauptprogramm mit World.pause() ebenfalls ohne Takt-Sperre läuft.</p>
     */
    void step() {
        synchronized (STUDENT) {
            List<Delivery> deliveries = collectEvents();
            synchronized (LOCK) {
                tick++;
                for (Shape shape : allShapes()) {
                    // neue Figuren erst ab dem übernächsten Takt: ihr Konstruktor ist dann sicher fertig
                    if (shape.getWorldRaw() != this || shape.addedAtTick() >= tick - 1) {
                        continue;
                    }
                    deliveries.add(new Delivery(Message.UPDATE, shape));
                }
            }
            for (Delivery delivery : deliveries) {
                deliver(delivery);
            }
        }
    }

    /** Die Welt ruft einen Auftrag einer Figur auf, z. B. update() oder onClick(). */
    private void deliver(Delivery delivery) {
        Shape receiver = delivery.receiver;
        synchronized (LOCK) {
            if (receiver.getWorldRaw() != this) {
                return; // inzwischen entfernt, z. B. von einer anderen Figur in diesem Takt
            }
        }
        IN_UPDATE.set(receiver);
        updating = receiver;
        try {
            switch (delivery.message) {
                case UPDATE -> receiver.update();
                case CLICK -> receiver.onClick();
                case KEY -> receiver.onKey(delivery.key);
                case FIELD_CLICK -> ((TextField) receiver).clickedAt(delivery.clickX, delivery.clickY);
                case FIELD_KEY -> ((TextField) receiver).keyPressed(delivery.key);
                case FIELD_TYPED -> ((TextField) receiver).typed(delivery.character);
            }
        } finally {
            IN_UPDATE.remove();
        }
        updating = null;
    }

    List<Shape> allShapes() {
        List<Shape> all = new ArrayList<>();
        for (Shape shape : shapes) {
            shape.collect(all);
        }
        return all;
    }

    /** Die innerste sichtbare Figur unter dem Punkt (in Gruppen hinein), oder null. Unter LOCK aufrufen. */
    Shape innermostAt(double x, double y) {
        Shape top = topmostAt(x, y);
        return top instanceof Group g ? g.innermostAt(x, y) : top;
    }

    /** Die oberste Figur bzw. Gruppe der obersten Ebene, die den Punkt enthält, oder null. */
    Shape topmostAt(double x, double y) {
        for (int i = shapes.size() - 1; i >= 0; i--) {
            Shape shape = shapes.get(i);
            if (shape.contains(x, y)) {
                return shape;
            }
        }
        return null;
    }

    private final Object stepGuard = new Object();
    private boolean stepping;

    private void report(Throwable e) {
        report(e, "Der Takt wurde angehalten, weil ein Fehler aufgetreten ist");
    }

    private void report(Throwable e, String what) {
        Shape shape = updating;
        updating = null;
        System.err.println(what + (shape != null ? " (Klasse " + shape.getClass().getSimpleName() + ")" : "") + ":");
        e.printStackTrace();
    }

    /** Der Takt-Thread ruft step() so oft pro Sekunde auf, wie setSpeed festlegt. */
    private final class Ticker extends Thread {
        Ticker() {
            super("Sprout-Takt");
            setDaemon(true);
        }

        @Override
        public void run() {
            long next = System.nanoTime();
            while (running) {
                try {
                    step();
                } catch (RuntimeException | Error e) {
                    running = false;
                    report(e);
                    return;
                }
                int rate = slowMotion ? Math.max(1, stepsPerSecond / SLOW_MOTION_FACTOR) : stepsPerSecond;
                next += NANOS_PER_SECOND / rate;
                long wait = next - System.nanoTime();
                if (wait > 0) {
                    try {
                        Thread.sleep(wait / NANOS_PER_MILLI, (int) (wait % NANOS_PER_MILLI));
                    } catch (InterruptedException e) {
                        return;
                    }
                } else if (wait < -MAX_LAG_NANOS) {
                    next = System.nanoTime(); // zu weit zurück: nicht aufholen
                }
            }
        }
    }

    /** Ein einzelner Schritt aus der Bedienleiste, in einem eigenen Thread; Fehler werden wie im Takt gemeldet. */
    private final class SingleStep extends Thread {
        SingleStep() {
            super("Sprout-Einzelschritt");
            setDaemon(true);
        }

        @Override
        public void run() {
            try {
                step();
            } catch (RuntimeException | Error e) {
                report(e);
            } finally {
                synchronized (stepGuard) {
                    stepping = false;
                }
            }
        }
    }

    private void paint(Painter painter) {
        for (Shape shape : allShapes()) {
            if (shape instanceof sprout.spi.Refreshable refreshable) {
                try {
                    refreshable.refresh();
                } catch (RuntimeException e) {
                    // eine Ansicht darf das Zeichnen nie verhindern
                }
            }
        }
        for (int i = 0; i < trace.size(); i++) {
            double[] segment = trace.get(i); // x1, y1, x2, y2, Linienstärke
            painter.line(segment[0], segment[1], segment[2], segment[3], segment[4], traceColors.get(i));
        }
        for (Shape shape : shapes) {
            shape.paintTree(painter);
        }
    }

    /** Die Sicht der Zeichentechnik auf diese Welt. */
    final class SceneView implements Scene {
        private double mouseX;
        private double mouseY;

        @Override
        public int width() {
            return width;
        }

        @Override
        public int height() {
            return height;
        }

        @Override
        public String title() {
            return "Sprout";
        }

        @Override
        public int background() {
            return Colors.value(background) | Colors.OPAQUE; // "none" ergibt Schwarz wie bisher
        }

        @Override
        public void paint(Painter painter) {
            World.this.paint(painter);
        }

        @Override
        public Object lock() {
            return LOCK;
        }

        @Override
        public void key(String name, boolean down) {
            // Hat ein Textfeld die Tastatur, sieht der Rest des Programms die Taste nicht (Loslassen schon)
            boolean typing;
            synchronized (LOCK) {
                typing = focus != null && focus.getWorldRaw() == World.this;
            }
            if (!typing || !down) {
                Keyboard.key(name, down);
            }
            if (down) {
                queueKey(name);
            }
        }

        @Override
        public void typed(char character) {
            if (!Character.isISOControl(character)) {
                queueTyped(character);
            }
        }

        @Override
        public void mouseMoved(double x, double y) {
            mouseX = x;
            mouseY = y;
            Mouse.moved(World.this, x, y);
        }

        @Override
        public void mouseButton(boolean down) {
            boolean wasPressed = Mouse.isPressed();
            Mouse.button(World.this, down);
            if (wasPressed && !down) {
                queueClick(mouseX, mouseY);
            }
        }

        @Override
        public void closed() {
            running = false;
            closed = true;
            synchronized (LOCK) {
                if (active == World.this) {
                    active = null; // die nächste Figur öffnet eine neue Welt mit neuem Fenster
                }
            }
            wakeEvents();
        }

        @Override
        public boolean hasTicker() {
            return started;
        }

        @Override
        public boolean isRunning() {
            return running;
        }

        @Override
        public void setRunning(boolean run) {
            if (run) {
                start();
            } else {
                // von der Bedienleiste angehalten: auch Klicks und Tasten warten
                holdByToolbar();
            }
        }

        @Override
        public void step() {
            // nicht im Zeichen-Thread: hält ein Debugger in update() an, soll das Fenster weiterzeichnen
            synchronized (stepGuard) {
                if (running || stepping) {
                    return;
                }
                stepping = true;
            }
            new SingleStep().start();
        }

        @Override
        public void setSlowMotion(boolean slow) {
            slowMotion = slow;
        }

        @Override
        public Object pick(double x, double y) {
            synchronized (LOCK) {
                return topmostAt(x, y);
            }
        }

        @Override
        public List<String> describe(Object picked) {
            synchronized (LOCK) {
                return Inspector.describe((Shape) picked, World.this);
            }
        }

        @Override
        public void paintOutlines(Painter painter, Object selected) {
            Inspector.paintOutlines(World.this, painter, (Shape) selected);
        }
    }
}
