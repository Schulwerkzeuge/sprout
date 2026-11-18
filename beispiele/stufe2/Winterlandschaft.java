// Stufe 2: Beide Schneemänner im Vergleich. Der zweite kann sich drehen, weil er eine Gruppe ist.
import sprout.*;

void main() {
    World welt = new World(800, 600);
    welt.setBackground("#dfe9f3");
    SchneemannEinzeln alt = new SchneemannEinzeln(200, 350);
    Schneemann neu = new Schneemann(550, 350);
    for (int i = 0; i < 60; i++) {
        alt.bewegeUm(1, 0);
        neu.moveBy(1, 0);
        if (i < 30) {
            neu.turnRight(1);
        } else {
            neu.turnLeft(1);
        }
        World.pause(30);
    }
}
