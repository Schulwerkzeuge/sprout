import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

/**
 * Nachbau der dokumentierten Schnittstelle der Abiturklasse Client (NRW) zum Ausprobieren: verbindet sich mit
 * einem Server und meldet jede eingehende Nachricht über processMessage.
 * Im Unterricht bitte die Originalklassen des Ministeriums verwenden.
 */
public abstract class Client {

    private Socket socket;
    private PrintWriter out;

    public Client(String pServerIP, int pServerPort) {
        try {
            socket = new Socket(pServerIP, pServerPort);
            out = new PrintWriter(socket.getOutputStream(), true);
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            Thread reader = new Thread(() -> {
                try {
                    String message;
                    while ((message = in.readLine()) != null) {
                        processMessage(message);
                    }
                } catch (IOException e) {
                    // Verbindung beendet
                }
                close();
            });
            reader.setDaemon(true);
            reader.start();
        } catch (IOException e) {
            socket = null;
        }
    }

    public boolean isConnected() {
        return socket != null && !socket.isClosed();
    }

    public void send(String pMessage) {
        if (isConnected()) {
            out.println(pMessage);
        }
    }

    public void close() {
        try {
            if (socket != null) {
                socket.close();
            }
        } catch (IOException e) {
            // schon geschlossen
        }
    }

    public abstract void processMessage(String pMessage);
}
