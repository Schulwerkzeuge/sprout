// Stufe 1: Objekte erzeugen und Methoden aufrufen (das Programm aus dem Lesetest).
// Start mit Java 25:  java -cp sprout.jar ErsteSchritte.java
import sprout.*;

void main() {
    Circle ball = new Circle(50, 100, 20);
    Rectangle wand = new Rectangle(300, 100, 20, 200);
    ball.setColor("red");
    while (!ball.touches(wand)) {
        ball.moveBy(10, 0);
        World.pause(50);
    }
    ball.setColor("blue");
    ball.moveBy(0, 50);   // 50 Pixel nach unten
}
