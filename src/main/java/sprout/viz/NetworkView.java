package sprout.viz;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import sprout.Group;
import sprout.Line;
import sprout.Rectangle;
import sprout.Shape;
import sprout.Text;
import sprout.Triangle;
import sprout.World;
import sprout.spi.PointerState;
import sprout.spi.Refreshable;

/**
 * Ein „Mithörer“ zwischen Clients und Server: Er nimmt auf einem eigenen Port Verbindungen an, reicht jede
 * Zeile unverändert an den Server weiter (und dessen Antworten zurück) und zeichnet dabei ein Ablaufdiagramm.
 *
 * <p>Am Programm ändert sich nichts außer der Portnummer, mit der sich die Clients verbinden:
 * {@code new NetworkView(5001, "localhost", 5000)} – der Server lauscht auf 5000, die Clients verbinden sich
 * mit 5001. Das funktioniert mit den Netzklassen aus NRW ebenso wie mit Eigenbauten, anderen
 * Programmiersprachen oder telnet, denn gezeigt wird genau das, was über die Leitung geht.</p>
 *
 * <p>Mit {@link #setHolding(boolean)} werden Nachrichten angehalten, bis man auf die Ansicht klickt (oder
 * {@link #releaseNext()} aufruft). So lässt sich z. B. zeigen, was passiert, wenn zwei Nachrichten in
 * anderer Reihenfolge ankommen als erwartet.</p>
 *
 * <p>Der Mithörer nimmt wie jeder Server Verbindungen aus dem ganzen Netz an, damit sich auch Clients auf
 * anderen Rechnern verbinden können. Alles läuft unverschlüsselt: keine echten Passwörter oder persönlichen
 * Daten schicken.</p>
 */
public class NetworkView extends Group implements Refreshable {

    /** So viele Einträge zeigt das Diagramm höchstens; ältere werden nur gezählt. */
    private static final int MAX_SHOWN_EVENTS = 15;
    private static final double ROW_HEIGHT = 30;
    private static final int MAX_MESSAGE_CHARS = 60;

    private static final String CLIENT_COLOR = "#1565c0";
    private static final String CLIENT_FILL = "#e3f2fd";
    private static final String SERVER_COLOR = "#2e7d32";
    private static final String SERVER_FILL = "#e8f5e9";
    private static final String MUTED = StructureView.MUTED;
    private static final String WAITING_COLOR = "#ef6c00";
    private static final String TITLE_COLOR = "#263238";
    private static final String FRAME_COLOR = "#eceff1";
    private static final String LIFELINE_COLOR = "#b0bec5";
    private static final String MESSAGE_BACKGROUND = "#fafafa";

    // Größe der Fläche
    private static final double WORLD_MARGIN_X = 40;
    private static final double WORLD_MARGIN_Y = 60;
    private static final double DEFAULT_MIN_WIDTH = 400;
    private static final double DEFAULT_MIN_HEIGHT = 300;
    private static final double MIN_WIDTH = 300;
    private static final double MIN_HEIGHT = 200;

    // Aufbau von oben nach unten, gemessen von der Oberkante der Fläche
    private static final double TITLE_BELOW_TOP = 14;
    private static final double HEADS_BELOW_TOP = 58;
    private static final double PORT_NOTE_ABOVE_HEAD = 22;
    private static final double EARLIER_NOTE_BELOW_HEAD = 24;
    private static final double FIRST_ROW_BELOW_HEAD = 52;
    private static final double LIFELINE_BOTTOM_MARGIN = 12;

    // Lebenslinien: Clients links, der Server rechts
    private static final double LIFELINE_SIDE_MARGIN = 90;
    private static final double MAX_CLIENT_SPACING = 140;
    /** So viel Platz bleibt zwischen dem letzten Client und dem Server mindestens für die Nachrichten. */
    private static final double MIN_MESSAGE_SPACE = 260;
    private static final double HEAD_HEIGHT = 30;
    private static final double MIN_HEAD_WIDTH = 84;
    private static final double HEAD_CHAR_WIDTH = 8;
    private static final double HEAD_PADDING = 20;

    // Nachrichten: Der Pfeil liegt etwas unter, der Text etwas über der Zeilenmitte
    private static final double ARROW_BELOW_ROW = 6;
    private static final double TEXT_ABOVE_ROW = 6;
    private static final double MESSAGE_CHAR_WIDTH = 7.2;
    private static final double MESSAGE_PADDING = 14;
    private static final double MESSAGE_BACKGROUND_HEIGHT = 18;
    private static final double MESSAGE_BACKGROUND_INSET = 20;
    private static final double NOTE_RIGHT_OF_LIFELINE = 8;
    private static final double NOTE_HALF_CHAR_WIDTH = 3.4;

    // Pfeile
    private static final double ARROW_HEAD = 10;
    private static final double ARROW_LINE_GAP = 8;
    private static final double ARROW_WIDTH = 2;
    private static final double DASH_LENGTH = 7;
    private static final double DASH_PERIOD = 12;

    // Schriftgrößen
    private static final double TITLE_SIZE = 14;
    private static final double HEAD_SIZE = 13;
    private static final double MESSAGE_SIZE = 12;
    private static final double EARLIER_NOTE_SIZE = 11;
    private static final double PORT_NOTE_SIZE = 10;

    private enum EventKind { MESSAGE, CONNECTED, DISCONNECTED }

    /** Ein Eintrag im Ablauf: Nachricht, Verbindungsaufbau oder -abbau. */
    private static final class Event {
        final int client;
        final boolean toServer;
        final String text;
        final EventKind kind;
        /** Nur Nachrichten können warten; alles andere gilt sofort als zugestellt. */
        volatile boolean released;
        /** Reihenfolge der Zustellung; so steht im Diagramm, was zuerst ankam, auch oben. */
        long deliveryNumber;

        Event(int client, boolean toServer, String text, EventKind kind) {
            this.client = client;
            this.toServer = toServer;
            this.text = text;
            this.kind = kind;
            this.released = kind != EventKind.MESSAGE;
        }
    }

    /** Ein verbundener Client: sein Name im Diagramm und der Port, unter dem der Server ihn sieht. */
    private static final class ClientInfo {
        final String name;
        /** 0, solange die Verbindung zum Server noch nicht steht. */
        final int portSeenByServer;

        ClientInfo(String name, int portSeenByServer) {
            this.name = name;
            this.portSeenByServer = portSeenByServer;
        }
    }

    private final int listenPort;
    private final String serverHost;
    private final int serverPort;
    /** Alle Einträge in der Reihenfolge ihres Eintreffens; zugleich die Sperre für den Netzwerkzustand. */
    private final List<Event> events = new ArrayList<>();
    private final List<ClientInfo> clients = new ArrayList<>();
    private volatile boolean holding;
    private volatile String problem;
    private ServerSocket listener;
    private String lastSignature;
    private final List<Shape> drawn = new ArrayList<>();
    private double width;
    private double height;
    private volatile boolean constructed;
    private long seenPresses;
    private long deliveredCount;
    /** y-Lage der gezeichneten wartenden Nachrichten, in Reihenfolge (für den Klick). */
    private final List<Double> waitingRows = new ArrayList<>();

    /** Der Mithörer lauscht auf listenPort und reicht an den Server auf demselben Rechner (Port serverPort) weiter. */
    public NetworkView(int listenPort, int serverPort) {
        this(listenPort, "localhost", serverPort);
    }

    /** Der Mithörer lauscht auf listenPort und reicht an serverHost:serverPort weiter; Anzeige in der Mitte der Welt. */
    public NetworkView(int listenPort, String serverHost, int serverPort) {
        this(listenPort, serverHost, serverPort, World.getActive().getWidth() / 2.0, World.getActive().getHeight() / 2.0);
    }

    /** Wie oben, mit Mittelpunkt (x|y). */
    public NetworkView(int listenPort, String serverHost, int serverPort, double x, double y) {
        super(x, y);
        boolean serverIsLocal = "localhost".equals(serverHost) || "127.0.0.1".equals(serverHost);
        if (listenPort == serverPort && serverIsLocal) {
            throw new IllegalArgumentException("Der Mithörer braucht einen eigenen Port: Der Server lauscht auf "
                + serverPort + ", die Clients verbinden sich z. B. mit " + (serverPort + 1) + ".");
        }
        this.listenPort = listenPort;
        this.serverHost = serverHost;
        this.serverPort = serverPort;
        this.width = Math.max(DEFAULT_MIN_WIDTH, World.getActive().getWidth() - WORLD_MARGIN_X);
        this.height = Math.max(DEFAULT_MIN_HEIGHT, World.getActive().getHeight() - WORLD_MARGIN_Y);
        try {
            listener = new ServerSocket(listenPort);
            startThread(this::acceptClients, "Sprout-Mithörer-" + listenPort);
        } catch (IOException e) {
            problem = "Port " + listenPort + " ist schon belegt oder nicht erlaubt: " + e.getMessage();
        }
        seenPresses = PointerState.presses();
        constructed = true;
    }

    /** Der Auftrag legt die Größe der Fläche fest (Standard: fast die ganze Welt). */
    public void setSize(double width, double height) {
        this.width = Math.max(MIN_WIDTH, width);
        this.height = Math.max(MIN_HEIGHT, height);
        lastSignature = null;
    }

    /** Der Auftrag hält Nachrichten an (true): Sie werden erst weitergereicht, wenn man auf die Ansicht klickt. */
    public void setHolding(boolean holding) {
        this.holding = holding;
        if (!holding) {
            synchronized (events) {
                for (Event event : events) {
                    if (!event.released) {
                        markDelivered(event);
                    }
                }
                events.notifyAll();
            }
        }
    }

    /** Die Anfrage liefert, ob Nachrichten angehalten werden. */
    public boolean isHolding() {
        return holding;
    }

    /** Der Auftrag reicht die älteste angehaltene Nachricht weiter. */
    public void releaseNext() {
        release(0);
    }

    /**
     * Der Auftrag reicht die angehaltene Nachricht mit der Nummer n weiter (0 = die älteste wartende). So lässt
     * sich eine spätere Nachricht vor einer früheren durchlassen – die Reihenfolge wird vertauscht.
     */
    public void release(int n) {
        synchronized (events) {
            int waitingIndex = 0;
            for (Event event : events) {
                if (event.released) {
                    continue;
                }
                if (waitingIndex == n) {
                    markDelivered(event);
                    events.notifyAll();
                    return;
                }
                waitingIndex++;
            }
        }
    }

    /** Die Anfrage liefert die Anzahl der Nachrichten, die gerade angehalten sind. */
    public int getWaitingCount() {
        synchronized (events) {
            int count = 0;
            for (Event event : events) {
                if (!event.released) {
                    count++;
                }
            }
            return count;
        }
    }

    /** Die Anfrage liefert die Anzahl der bisher übertragenen Nachrichten (beide Richtungen). */
    public int getMessageCount() {
        synchronized (events) {
            int count = 0;
            for (Event event : events) {
                if (event.kind == EventKind.MESSAGE && event.released) {
                    count++;
                }
            }
            return count;
        }
    }

    /** Der Auftrag schließt den Port des Mithörers; neue Clients können sich danach nicht mehr verbinden. */
    public void close() {
        try {
            if (listener != null) {
                listener.close();
            }
        } catch (IOException e) {
            // Schließen scheitert nur, wenn der Port schon zu ist; dann ist nichts mehr zu tun
        }
    }

    /**
     * Ein Klick auf die Ansicht reicht im Anhaltemodus die nächste Nachricht weiter – auch ohne laufenden Takt,
     * deshalb wird das Drücken der Maus beim Zeichnen abgefragt statt über onClick().
     */
    private void handleClick() {
        long presses = PointerState.presses();
        if (presses == seenPresses) {
            return;
        }
        seenPresses = presses;
        double[] press = PointerState.lastPress();
        boolean inside = Math.abs(press[0] - getX()) <= width / 2 && Math.abs(press[1] - getY()) <= height / 2;
        if (!holding || !inside) {
            return;
        }
        // Klick auf eine wartende Nachricht: genau diese; sonst die älteste
        double localY = press[1] - getY();
        int clickedWaiting = 0;
        for (int i = 0; i < waitingRows.size(); i++) {
            if (Math.abs(waitingRows.get(i) - localY) <= ROW_HEIGHT / 2) {
                clickedWaiting = i;
            }
        }
        release(clickedWaiting);
    }

    // ------------------------------------------------------------------
    // Weiterreichen: je Client ein Thread für jede Richtung

    private static void startThread(Runnable task, String name) {
        Thread thread = new Thread(task, name);
        thread.setDaemon(true);
        thread.start();
    }

    /** Wartet auf Clients und startet für jeden das Weiterreichen. */
    private void acceptClients() {
        while (!listener.isClosed()) {
            try {
                Socket client = listener.accept();
                int clientIndex;
                synchronized (events) {
                    clientIndex = clients.size();
                    clients.add(new ClientInfo(clientName(clientIndex), 0));
                }
                startThread(() -> relay(client, clientIndex), "Sprout-Mithörer-Client-" + (clientIndex + 1));
            } catch (IOException e) {
                return;
            }
        }
    }

    private static String clientName(int clientIndex) {
        return "Client " + (clientIndex + 1);
    }

    /** Verbindet sich für einen Client mit dem Server und reicht danach in beide Richtungen weiter. */
    private void relay(Socket client, int clientIndex) {
        Socket server;
        try {
            server = new Socket(serverHost, serverPort);
        } catch (IOException e) {
            record(new Event(clientIndex, true, "Server " + serverHost + ":" + serverPort + " nicht erreichbar",
                EventKind.DISCONNECTED));
            closeQuietly(client);
            return;
        }
        synchronized (events) {
            clients.set(clientIndex, new ClientInfo(clientName(clientIndex), server.getLocalPort()));
        }
        record(new Event(clientIndex, true, "verbindet sich", EventKind.CONNECTED));
        startThread(() -> forwardLines(server, client, clientIndex, false), "Sprout-Mithörer-zurück-" + (clientIndex + 1));
        forwardLines(client, server, clientIndex, true);
    }

    /** Liest zeilenweise von from und schreibt nach to; jede Zeile wird zuvor eingetragen (und ggf. angehalten). */
    private void forwardLines(Socket from, Socket to, int clientIndex, boolean toServer) {
        try {
            BufferedReader in = new BufferedReader(new InputStreamReader(from.getInputStream(), StandardCharsets.UTF_8));
            PrintWriter out = new PrintWriter(new OutputStreamWriter(to.getOutputStream(), StandardCharsets.UTF_8), true);
            String line;
            while ((line = in.readLine()) != null) {
                Event message = new Event(clientIndex, toServer, line, EventKind.MESSAGE);
                message.released = !holding;
                record(message);
                synchronized (events) {
                    while (!message.released) {
                        events.wait();
                    }
                }
                out.println(line);
            }
        } catch (IOException | InterruptedException e) {
            // die andere Seite hat die Verbindung beendet; aufgeräumt wird im finally-Block
        } finally {
            if (toServer) {
                record(new Event(clientIndex, true, "trennt die Verbindung", EventKind.DISCONNECTED));
            }
            closeQuietly(from);
            closeQuietly(to);
        }
    }

    private void record(Event event) {
        synchronized (events) {
            if (event.released) {
                event.deliveryNumber = ++deliveredCount;
            }
            events.add(event);
            events.notifyAll();
        }
    }

    /** Unter der Sperre events aufrufen. */
    private void markDelivered(Event event) {
        event.released = true;
        event.deliveryNumber = ++deliveredCount;
    }

    private static void closeQuietly(Socket socket) {
        try {
            socket.close();
        } catch (IOException e) {
            // die Verbindung ist ohnehin am Ende; ein Fehler beim Schließen ändert daran nichts
        }
    }

    // ------------------------------------------------------------------
    // Zeichnen

    /** Intern: wird vor jedem Zeichnen aufgerufen. */
    @Override
    public void refresh() {
        if (!constructed || getWorld() == null) {
            return;
        }
        handleClick();
        List<Event> eventsInOrder;
        List<ClientInfo> clientsNow;
        synchronized (events) {
            eventsInOrder = inDisplayOrder(events);
            clientsNow = new ArrayList<>(clients);
        }
        String signature = signature(eventsInOrder, clientsNow.size());
        if (signature.equals(lastSignature)) {
            return;
        }
        lastSignature = signature;
        for (Shape shape : drawn) {
            remove(shape);
        }
        drawn.clear();
        build(eventsInOrder, clientsNow);
    }

    /** Zugestellte Einträge in der Reihenfolge der Zustellung, wartende darunter in der Reihenfolge ihrer Ankunft. */
    private static List<Event> inDisplayOrder(List<Event> arrivalOrder) {
        List<Event> ordered = new ArrayList<>();
        for (Event event : arrivalOrder) {
            if (event.released) {
                ordered.add(event);
            }
        }
        ordered.sort((first, second) -> Long.compare(first.deliveryNumber, second.deliveryNumber));
        for (Event event : arrivalOrder) {
            if (!event.released) {
                ordered.add(event);
            }
        }
        return ordered;
    }

    /** Ändert sich genau dann, wenn das Diagramm neu gezeichnet werden muss. */
    private String signature(List<Event> eventsInOrder, int clientCount) {
        StringBuilder text = new StringBuilder().append(problem).append(holding).append(width).append(height).append(clientCount);
        for (Event event : eventsInOrder) {
            text.append(event.released ? '+' : '-');
        }
        return text.append(eventsInOrder.size()).toString();
    }

    private <T extends Shape> T keep(T shape) {
        add(shape);
        drawn.add(shape);
        return shape;
    }

    private void label(double x, double y, String content, double size, String color) {
        Text text = keep(new Text(x, y, content));
        text.setSize(size);
        text.setColor(color);
    }

    private void build(List<Event> eventsInOrder, List<ClientInfo> clientsNow) {
        waitingRows.clear();
        double top = -height / 2;
        drawFrameAndTitle(top);
        if (problem != null) {
            label(0, 0, problem, TITLE_SIZE, "crimson");
            return;
        }
        int lifelineCount = Math.max(1, clientsNow.size());
        double serverX = width / 2 - LIFELINE_SIDE_MARGIN;
        double firstClientX = -width / 2 + LIFELINE_SIDE_MARGIN;
        double clientSpacing = lifelineCount == 1
            ? 0
            : Math.min(MAX_CLIENT_SPACING, (serverX - firstClientX - MIN_MESSAGE_SPACE) / (lifelineCount - 1));
        double[] clientX = new double[lifelineCount];
        for (int i = 0; i < lifelineCount; i++) {
            clientX[i] = firstClientX + i * clientSpacing;
        }
        double headY = top + HEADS_BELOW_TOP;
        double bottom = height / 2 - LIFELINE_BOTTOM_MARGIN;
        for (int i = 0; i < lifelineCount; i++) {
            ClientInfo client = i < clientsNow.size() ? clientsNow.get(i) : new ClientInfo("noch kein Client", 0);
            drawLifeline(clientX[i], headY, bottom, client.name, client.portSeenByServer, CLIENT_COLOR, CLIENT_FILL);
        }
        drawLifeline(serverX, headY, bottom, "Server", 0, SERVER_COLOR, SERVER_FILL);

        double middleX = (firstClientX + serverX) / 2;
        if (eventsInOrder.isEmpty()) {
            label(middleX, 0, "Noch kein Verkehr. Clients verbinden sich mit Port " + listenPort + ".", TITLE_SIZE, MUTED);
            return;
        }
        int firstShown = Math.max(0, eventsInOrder.size() - MAX_SHOWN_EVENTS);
        if (firstShown > 0) {
            label(middleX, headY + EARLIER_NOTE_BELOW_HEAD, "… " + firstShown + " frühere Einträge", EARLIER_NOTE_SIZE, MUTED);
        }
        double rowY = headY + FIRST_ROW_BELOW_HEAD;
        for (int i = firstShown; i < eventsInOrder.size(); i++) {
            Event event = eventsInOrder.get(i);
            double lifelineX = clientX[Math.min(event.client, lifelineCount - 1)];
            if (event.kind == EventKind.MESSAGE) {
                drawMessage(event, lifelineX, serverX, rowY);
            } else {
                String color = event.kind == EventKind.CONNECTED ? SERVER_COLOR : MUTED;
                double textX = lifelineX + NOTE_RIGHT_OF_LIFELINE + event.text.length() * NOTE_HALF_CHAR_WIDTH;
                label(textX, rowY, event.text, MESSAGE_SIZE, color);
            }
            rowY += ROW_HEIGHT;
        }
    }

    private void drawFrameAndTitle(double top) {
        Rectangle frame = keep(new Rectangle(0, 0, width, height));
        frame.setColor("none");
        frame.setBorderColor(FRAME_COLOR);
        String title = "Mithörer · Clients → Port " + listenPort + " → Server " + serverHost + ":" + serverPort
            + (holding ? " · Nachrichten werden angehalten (Klick reicht weiter)" : "");
        label(0, top + TITLE_BELOW_TOP, title, TITLE_SIZE, TITLE_COLOR);
    }

    /** Eine Nachricht als Pfeil zwischen Client und Server, darüber ihr Text; wartende gestrichelt. */
    private void drawMessage(Event message, double lifelineX, double serverX, double rowY) {
        boolean waiting = !message.released;
        String color = waiting ? WAITING_COLOR : message.toServer ? CLIENT_COLOR : SERVER_COLOR;
        double fromX = message.toServer ? lifelineX : serverX;
        double toX = message.toServer ? serverX : lifelineX;
        drawArrow(fromX, toX, rowY + ARROW_BELOW_ROW, color, waiting);
        String text = message.text.length() > MAX_MESSAGE_CHARS
            ? message.text.substring(0, MAX_MESSAGE_CHARS - 1) + "…"
            : message.text;
        if (waiting) {
            text = text + "   (wartet)";
            waitingRows.add(rowY);
        }
        // heller Hintergrund, damit der Text über kreuzenden Lebenslinien lesbar bleibt
        double middleX = (fromX + toX) / 2;
        double backgroundWidth = Math.min(Math.abs(toX - fromX) - MESSAGE_BACKGROUND_INSET,
            text.length() * MESSAGE_CHAR_WIDTH + MESSAGE_PADDING);
        Rectangle background = keep(new Rectangle(middleX, rowY - TEXT_ABOVE_ROW, backgroundWidth, MESSAGE_BACKGROUND_HEIGHT));
        background.setColor(MESSAGE_BACKGROUND);
        label(middleX, rowY - TEXT_ABOVE_ROW, text, MESSAGE_SIZE, color);
    }

    /** Kopf (Name im Kasten) und senkrechte Linie eines Teilnehmers. */
    private void drawLifeline(double x, double headY, double bottom, String name, int portSeenByServer, String color, String fill) {
        if (portSeenByServer != 0) {
            // so heißt dieser Client beim Server, z. B. in processMessage(ip, port, …)
            label(x, headY - PORT_NOTE_ABOVE_HEAD, "Server sieht Port " + portSeenByServer, PORT_NOTE_SIZE, MUTED);
        }
        double headWidth = Math.max(MIN_HEAD_WIDTH, name.length() * HEAD_CHAR_WIDTH + HEAD_PADDING);
        Rectangle head = keep(new Rectangle(x, headY, headWidth, HEAD_HEIGHT));
        head.setColor(fill);
        head.setBorderColor(color);
        label(x, headY, name, HEAD_SIZE, color);
        Line line = keep(new Line(x, headY + HEAD_HEIGHT / 2, x, bottom));
        line.setColor(LIFELINE_COLOR);
        line.setWidth(1);
    }

    /** Ein waagerechter Pfeil von fromX nach toX auf der Höhe y, durchgezogen oder gestrichelt. */
    private void drawArrow(double fromX, double toX, double y, String color, boolean dashed) {
        double direction = Math.signum(toX - fromX); // +1 nach rechts, -1 nach links
        if (dashed) {
            double lineEnd = toX - ARROW_HEAD * direction;
            for (double dashStart = fromX; direction * (lineEnd - dashStart) > 0; dashStart += DASH_PERIOD * direction) {
                double dashEnd = direction > 0
                    ? Math.min(dashStart + DASH_LENGTH, lineEnd)
                    : Math.max(dashStart - DASH_LENGTH, lineEnd);
                drawSegment(dashStart, dashEnd, y, color);
            }
        } else {
            drawSegment(fromX, toX - ARROW_LINE_GAP * direction, y, color);
        }
        Triangle head = keep(new Triangle(toX - ARROW_HEAD / 2 * direction, y, ARROW_HEAD, ARROW_HEAD));
        head.setColor(color);
        double pointingRight = 90; // ein Dreieck zeigt ohne Drehung nach oben
        head.rotateTo(direction > 0 ? pointingRight : -pointingRight);
    }

    private void drawSegment(double fromX, double toX, double y, String color) {
        Line segment = keep(new Line(fromX, y, toX, y));
        segment.setColor(color);
        segment.setWidth(ARROW_WIDTH);
    }
}
