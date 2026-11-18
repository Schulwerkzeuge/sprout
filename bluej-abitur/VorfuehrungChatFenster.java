import sprout.*;

/**
 * Zwei Chat-Oberflächen in einer Welt, verbunden mit einem ChatServer (Port 5000).
 * Rechtsklick auf VorfuehrungChatFenster und starten() wählen. Ein Klick in ein Feld gibt ihm die Tastatur;
 * „Anmelden“ nimmt den eingegebenen Namen, danach wird aus dem Knopf „Senden“.
 * ChatClient bleibt unverändert: AnzeigeClient erbt von ihm und zeigt empfangene Nachrichten zusätzlich an.
 */
public class VorfuehrungChatFenster {

    public static void starten() {
        new World(1060, 520).setBackground("#f5f7fa");
        new ChatServer(5000);
        new ChatFenster(270, 250, "localhost", 5000);
        new ChatFenster(790, 250, "localhost", 5000);
    }
}
