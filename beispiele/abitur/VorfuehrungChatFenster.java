// Zwei Chat-Oberflächen in einer Welt, verbunden mit einem ChatServer. Ein Klick in ein Feld gibt ihm die
// Tastatur; „Anmelden“ nimmt den eingegebenen Namen, danach wird aus dem Knopf „Senden“.
import sprout.*;

void main() {
    new World(1060, 520).setBackground("#f5f7fa");
    new ChatServer(5000);
    new ChatFenster(270, 250, "localhost", 5000);
    new ChatFenster(790, 250, "localhost", 5000);
}
