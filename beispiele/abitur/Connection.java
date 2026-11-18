import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

/**
 * Nachbau der dokumentierten Schnittstelle der Abiturklasse Connection (NRW) zum Ausprobieren: eine einfache
 * Verbindung, bei der receive() wartet, bis eine Nachricht kommt.
 * Im Unterricht bitte die Originalklassen des Ministeriums verwenden.
 */
public class Connection {

    private Socket socket;
    private BufferedReader fromServer;
    private PrintWriter toServer;

    public Connection(String pServerIP, int pServerPort) {
        try {
            socket = new Socket(pServerIP, pServerPort);
            toServer = new PrintWriter(socket.getOutputStream(), true);
            fromServer = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        } catch (IOException e) {
            socket = null;
        }
    }

    public String receive() {
        try {
            return fromServer.readLine();
        } catch (Exception e) {
            return null;
        }
    }

    public void send(String pMessage) {
        if (toServer != null) {
            toServer.println(pMessage);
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
}
