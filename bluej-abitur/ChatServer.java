/**
 * Lösungsklasse im Abiturstil: ein Chat-Server mit der Abiturklasse Server. Kein Sprout.
 *
 * Protokoll (eine Zeile je Nachricht):
 *   Client an Server: ANMELDEN:name   SAGE:text   ABMELDEN
 *   Server an Client: OK   FEHLER:grund   NEU:name   VON:name:text   WEG:name   TSCHUESS
 */
public class ChatServer extends Server {

    private List<Teilnehmer> teilnehmer;

    public ChatServer(int pPort) {
        super(pPort);
        teilnehmer = new List<Teilnehmer>();
    }

    public void processNewConnection(String pClientIP, int pClientPort) {
        // erst nach ANMELDEN gilt jemand als Teilnehmer
    }

    public void processMessage(String pClientIP, int pClientPort, String pMessage) {
        Teilnehmer t = suche(pClientIP, pClientPort);
        if (pMessage.startsWith("ANMELDEN:")) {
            String name = pMessage.substring(9);
            if (t != null) {
                send(pClientIP, pClientPort, "FEHLER:schon angemeldet");
            } else if (name.isEmpty() || sucheName(name) != null) {
                send(pClientIP, pClientPort, "FEHLER:Name vergeben");
            } else {
                teilnehmer.append(new Teilnehmer(pClientIP, pClientPort, name));
                send(pClientIP, pClientPort, "OK");
                sendToAll("NEU:" + name);
            }
        } else if (t == null) {
            send(pClientIP, pClientPort, "FEHLER:erst anmelden");
        } else if (pMessage.startsWith("SAGE:")) {
            sendToAll("VON:" + t.getName() + ":" + pMessage.substring(5));
        } else if (pMessage.equals("ABMELDEN")) {
            send(pClientIP, pClientPort, "TSCHUESS");
            closeConnection(pClientIP, pClientPort);
        } else {
            send(pClientIP, pClientPort, "FEHLER:unbekannter Befehl");
        }
    }

    public void processClosingConnection(String pClientIP, int pClientPort) {
        Teilnehmer t = suche(pClientIP, pClientPort);
        if (t != null) {
            entferne(t);
            sendToAll("WEG:" + t.getName());
        }
    }

    private Teilnehmer suche(String pIP, int pPort) {
        teilnehmer.toFirst();
        while (teilnehmer.hasAccess()) {
            Teilnehmer t = teilnehmer.getContent();
            if (t.getIP().equals(pIP) && t.getPort() == pPort) {
                return t;
            }
            teilnehmer.next();
        }
        return null;
    }

    private Teilnehmer sucheName(String pName) {
        teilnehmer.toFirst();
        while (teilnehmer.hasAccess()) {
            if (teilnehmer.getContent().getName().equals(pName)) {
                return teilnehmer.getContent();
            }
            teilnehmer.next();
        }
        return null;
    }

    private void entferne(Teilnehmer pT) {
        teilnehmer.toFirst();
        while (teilnehmer.hasAccess() && teilnehmer.getContent() != pT) {
            teilnehmer.next();
        }
        teilnehmer.remove();
    }
}
