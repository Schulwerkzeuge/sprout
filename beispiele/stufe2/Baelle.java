// Stufe 2: Zwanzig Bälle, die von den Rändern abprallen. Die Welt übernimmt die Schleife.
import sprout.*;

void main() {
    World welt = new World(800, 600);
    for (int i = 0; i < 20; i++) {
        new Ball(400, 300, Math.random() * 10 - 5, Math.random() * 10 - 5);
    }
    welt.start();
}
