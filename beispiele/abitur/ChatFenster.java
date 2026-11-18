import sprout.*;

/**
 * Eine Oberfläche für den Chat als Gruppe: Eingabefeld, zwei Knöpfe, Verlauf. Die Gruppe bearbeitet die
 * Klicks ihrer Knöpfe selbst und prüft, welcher gemeint war. ChatClient bleibt unverändert.
 */
public class ChatFenster extends Group {

    private TextArea verlauf;
    private TextField eingabe;
    private Button anmelden;
    private Button senden;
    private AnzeigeClient client;

    public ChatFenster(double x, double y, String server, int port) {
        super(x, y);
        verlauf = new TextArea(0, -30, 460, 300);
        eingabe = new TextField(-60, 150, 340);
        anmelden = new Button(180, 150, 100, 34, "Anmelden");
        senden = new Button(180, 150, 100, 34, "Senden");
        senden.setVisible(false);
        add(verlauf);
        add(eingabe);
        add(anmelden);
        add(senden);
        client = new AnzeigeClient(server, port, verlauf);
        eingabe.focus();
    }

    public void onClick() {
        if (anmelden.isVisible() && anmelden.contains(Mouse.getX(), Mouse.getY()) && !eingabe.isEmpty()) {
            client.anmelden(eingabe.getText());
            anmelden.setVisible(false);
            senden.setVisible(true);
            eingabe.clear();
        } else if (senden.isVisible() && senden.contains(Mouse.getX(), Mouse.getY()) && !eingabe.isEmpty()) {
            client.sagen(eingabe.getText());
            eingabe.clear();
        }
        eingabe.focus();
    }
}
