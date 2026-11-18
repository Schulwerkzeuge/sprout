import sprout.TextArea;

/** Ein ChatClient, der empfangene Nachrichten zusätzlich anzeigt. ChatClient selbst bleibt unverändert. */
public class AnzeigeClient extends ChatClient {

    private TextArea anzeige;

    public AnzeigeClient(String pServerIP, int pServerPort, TextArea pAnzeige) {
        super(pServerIP, pServerPort);
        anzeige = pAnzeige;
    }

    public void processMessage(String pMessage) {
        super.processMessage(pMessage);
        anzeige.append(pMessage);
    }
}
