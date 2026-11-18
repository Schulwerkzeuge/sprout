/** Lösungsklasse im Abiturstil: ein Chat-Client mit der Abiturklasse Client. Kein Sprout. */
public class ChatClient extends Client {

    private List<String> empfangen;

    public ChatClient(String pServerIP, int pServerPort) {
        super(pServerIP, pServerPort);
        empfangen = new List<String>();
    }

    public void anmelden(String pName) {
        send("ANMELDEN:" + pName);
    }

    public void sagen(String pText) {
        send("SAGE:" + pText);
    }

    public void abmelden() {
        send("ABMELDEN");
    }

    public void processMessage(String pMessage) {
        empfangen.append(pMessage);
    }

    /** Liefert die Anzahl der bisher empfangenen Nachrichten. */
    public int anzahlEmpfangen() {
        int n = 0;
        empfangen.toFirst();
        while (empfangen.hasAccess()) {
            n++;
            empfangen.next();
        }
        return n;
    }
}
