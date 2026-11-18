import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Nachbau der dokumentierten Schnittstelle der Abiturklasse Server (NRW) zum Ausprobieren: nimmt Verbindungen
 * an und meldet neue Verbindungen, Nachrichten und Verbindungsenden über die drei abstrakten Methoden.
 * Im Unterricht bitte die Originalklassen des Ministeriums verwenden.
 */
public abstract class Server {

    private ServerSocket serverSocket;
    private final CopyOnWriteArrayList<Handler> handlers = new CopyOnWriteArrayList<>();

    private class Handler extends Thread {
        private final Socket socket;
        private final BufferedReader in;
        private final PrintWriter out;
        private final String ip;
        private final int port;

        Handler(Socket pSocket) throws IOException {
            socket = pSocket;
            in = new BufferedReader(new InputStreamReader(pSocket.getInputStream()));
            out = new PrintWriter(pSocket.getOutputStream(), true);
            ip = pSocket.getInetAddress().getHostAddress();
            port = pSocket.getPort();
            setDaemon(true);
        }

        public void run() {
            try {
                String message;
                while ((message = in.readLine()) != null) {
                    processMessage(ip, port, message);
                }
            } catch (IOException e) {
                // Verbindung beendet
            }
            if (handlers.remove(this)) {
                processClosingConnection(ip, port);
            }
            shut();
        }

        void shut() {
            try {
                socket.close();
            } catch (IOException e) {
                // schon geschlossen
            }
        }
    }

    public Server(int pPort) {
        try {
            serverSocket = new ServerSocket(pPort);
            Thread acceptor = new Thread(() -> {
                while (isOpen()) {
                    try {
                        Handler h = new Handler(serverSocket.accept());
                        handlers.add(h);
                        processNewConnection(h.ip, h.port);
                        h.start();
                    } catch (IOException e) {
                        // geschlossen
                    }
                }
            });
            acceptor.setDaemon(true);
            acceptor.start();
        } catch (IOException e) {
            serverSocket = null;
        }
    }

    public boolean isOpen() {
        return serverSocket != null && !serverSocket.isClosed();
    }

    private Handler find(String pClientIP, int pClientPort) {
        for (Handler h : handlers) {
            if (h.ip.equals(pClientIP) && h.port == pClientPort) {
                return h;
            }
        }
        return null;
    }

    public boolean isConnectedTo(String pClientIP, int pClientPort) {
        return find(pClientIP, pClientPort) != null;
    }

    public void send(String pClientIP, int pClientPort, String pMessage) {
        Handler h = find(pClientIP, pClientPort);
        if (h != null) {
            h.out.println(pMessage);
        }
    }

    public void sendToAll(String pMessage) {
        for (Handler h : handlers) {
            h.out.println(pMessage);
        }
    }

    public void closeConnection(String pClientIP, int pClientPort) {
        Handler h = find(pClientIP, pClientPort);
        if (h != null && handlers.remove(h)) {
            processClosingConnection(pClientIP, pClientPort);
            h.shut();
        }
    }

    public void close() {
        for (Handler h : handlers) {
            closeConnection(h.ip, h.port);
        }
        try {
            if (serverSocket != null) {
                serverSocket.close();
            }
        } catch (IOException e) {
            // schon geschlossen
        }
    }

    public abstract void processNewConnection(String pClientIP, int pClientPort);

    public abstract void processMessage(String pClientIP, int pClientPort, String pMessage);

    public abstract void processClosingConnection(String pClientIP, int pClientPort);
}
