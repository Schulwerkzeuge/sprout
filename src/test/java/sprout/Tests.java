package sprout;

import java.util.ArrayList;
import java.util.List;

import sprout.viz.ArrayView;

/**
 * Einfache Tests ohne zusätzliche Bibliotheken. Aufruf mit -Dsprout.headless=true.
 * Ein Ordnername als Argument speichert zusätzlich Bilder zum Ansehen.
 */
public final class Tests {

    private static int passed;
    private static final List<String> FAILED = new ArrayList<>();

    public static void main(String[] args) throws Exception {
        String out = args.length > 0 ? args[0] : null;

        test("Farben: Namen, Hexwerte, RGB", () -> {
            check(Colors.parse("red") == 0xffe53935, "red");
            check(Colors.parse(" #FF8800 ") == 0xffff8800, "hex mit Leerzeichen");
            check(Colors.parse("none") == 0, "none");
            check(Colors.rgb(1, 2, 3) == 0xff010203, "rgb");
        });
        test("Farben: deutsche Namen und Tippfehler werden erklärt", () -> {
            expect(() -> Colors.parse("blau"), "Meintest du \"blue\"?");
            expect(() -> Colors.parse("gren"), "\"green\"");
            expect(() -> Colors.parse("oragne"), "Meintest du \"orange\"?");
            expect(() -> Colors.parse("#12345"), "sechs Stellen");
            expect(() -> Colors.rgb(300, 0, 0), "Rotanteil");
        });
        test("Kreis berührt Kreis", () -> {
            new World();
            Circle a = new Circle(100, 100, 20);
            Circle b = new Circle(139, 100, 20);
            Circle c = new Circle(141, 100, 20);
            check(a.touches(b), "a-b");
            check(!a.touches(c), "a-c");
            check(!a.touches(a), "sich selbst");
        });
        test("Gedrehtes Rechteck", () -> {
            new World();
            Rectangle r = new Rectangle(200, 200, 100, 10);
            Circle probe = new Circle(200, 245, 5);
            check(!r.touches(probe), "vor dem Drehen");
            r.turnRight(90);
            check(r.touches(probe), "nach dem Drehen");
            check(r.contains(200, 249) && !r.contains(240, 200), "contains nach Drehen");
        });
        test("Dreieck, Linie, Rechteck", () -> {
            new World();
            Triangle t = new Triangle(100, 100, 80, 70);
            check(t.contains(100, 70) && !t.contains(65, 70), "Spitze oben, Ecke außen");
            Line l = new Line(0, 300, 400, 300);
            Rectangle wall = new Rectangle(200, 330, 50, 50);
            check(!l.touches(wall), "Linie über der Wand");
            wall.moveBy(0, -20);
            check(l.touches(wall), "Linie berührt Wand");
            check(Math.abs(l.getX1()) < 1e-9 && Math.abs(l.getX2() - 400) < 1e-9, "Endpunkte");
            l.turnRight(90);
            check(Math.abs(l.getY1() - 100) < 1e-9 && Math.abs(l.getX1() - 200) < 1e-9, "gedrehte Endpunkte");
        });
        test("Gruppe: relative Koordinaten, Drehen, Berühren", () -> {
            new World();
            Group g = new Group(300, 300);
            Circle kopf = new Circle(0, -50, 10);
            g.add(kopf);
            check(kopf.getX() == 0 && kopf.getY() == -50, "relative Koordinaten bleiben");
            check(g.contains(300, 250), "Teil liegt über der Gruppe");
            g.turnRight(90);
            check(g.contains(350, 300), "Teil dreht sich mit (Uhrzeigersinn: oben -> rechts)");
            Circle probe = new Circle(355, 300, 3);
            check(g.touches(probe) && probe.touches(g), "Berührung über Teil");
            g.scale(2);
            check(g.contains(400, 300), "Teil skaliert mit");
            g.setColor("red");
            check(kopf.color() == Colors.parse("red"), "Gruppenfarbe färbt Teile");
            expect(() -> g.add(g), "nicht selbst enthalten");
            Group h = new Group();
            h.add(g);
            expect(() -> g.add(h), "gegenseitig");
        });
        test("Entfernen", () -> {
            new World();
            Circle a = new Circle(100, 100, 20);
            Circle b = new Circle(110, 100, 20);
            check(a.touches(b), "vorher");
            b.remove();
            check(!a.touches(b) && b.getWorld() == null, "nachher");
            Group g = new Group(100, 100);
            Circle c = new Circle(0, 0, 5);
            g.add(c);
            g.remove(c);
            check(g.size() == 0 && c.getWorld() == null, "aus Gruppe entfernt");
            expect(() -> g.add(c), "schon entfernt");
        });
        test("Unsichtbare Figuren berühren nichts", () -> {
            new World();
            Circle a = new Circle(100, 100, 20);
            Circle b = new Circle(110, 100, 20);
            b.setVisible(false);
            check(!a.touches(b), "unsichtbar");
        });
        test("Takt: update() erst ab dem übernächsten Schritt, dann in jedem", () -> {
            World w = new World();
            Counter c = new Counter();
            w.step();
            check(c.count == 0, "erster Schritt ausgelassen, war " + c.count);
            w.step();
            w.step();
            check(c.count == 2, "danach jeder Schritt, war " + c.count);
            Group g = new Group();
            Counter inner = new Counter();
            g.add(inner);
            w.step();
            w.step();
            w.step();
            check(inner.count == 2, "auch Teile von Gruppen, war " + inner.count);
        });
        test("update() läuft ohne Takt-Sperre (Debugger hält das Fenster nicht an)", () -> {
            World w = new World();
            LockProbe p = new LockProbe();
            w.step();
            w.step();
            check(p.calls == 1 && !p.heldLock, "update() lief mit gehaltener Sperre");
        });
        test("World.pause() in update() wird erklärt", () -> {
            World w = new World();
            new Pauser();
            w.step();
            expect(w::step, "darf nicht in update()");
            check(!w.isRunning(), "Welt läuft nicht");
        });
        test("Takt-Thread läuft und lässt sich anhalten", () -> {
            World w = new World();
            w.setSpeed(200);
            Counter c = new Counter();
            w.start();
            Thread.sleep(300);
            w.stop();
            Thread.sleep(50);
            int n = c.count;
            Thread.sleep(100);
            check(n > 20, "Schritte gezählt: " + n);
            check(c.count == n, "steht nach stop()");
            expect(() -> w.setSpeed(0), "zwischen 1 und 240");
        });
        test("Halb gebaute Figuren: neue Gruppen bei laufendem Takt", () -> {
            World w = new World();
            w.setSpeed(240);
            new Circle(); // damit der Takt etwas zu tun hat
            w.start();
            long end = System.currentTimeMillis() + 600;
            int made = 0;
            while (System.currentTimeMillis() < end) {
                Group g = new Group(10, 10);
                g.add(new Circle(0, 0, 3));
                g.remove();
                made++;
            }
            check(w.isRunning(), "der Takt ist abgestürzt (nach " + made + " Gruppen)");
            w.stop();
        });
        test("Stift zeichnet ein Quadrat und kehrt zurück", () -> {
            World w = new World();
            Pen p = new Pen(100, 100);
            for (int i = 0; i < 4; i++) {
                p.forward(50);
                p.turnRight(90);
            }
            check(Math.abs(p.getX() - 100) < 1e-9 && Math.abs(p.getY() - 100) < 1e-9, "zurück am Start");
            check(p.getRotation() == 0, "Richtung 0");
            p.turnRight(90);
            p.forward(10);
            check(Math.abs(p.getY() - 110) < 1e-9, "90 Grad = nach unten");
            p.turnLeft(180);
            check(p.getRotation() == 270, "links herum");
            w.clear();
        });
        test("Alle Figuren: vorwärts in Blickrichtung", () -> {
            new World();
            Rectangle auto = new Rectangle(100, 100, 40, 20);
            auto.forward(50);
            check(Math.abs(auto.getX() - 150) < 1e-9, "nach rechts");
            auto.turnRight(90);
            auto.forward(10);
            check(Math.abs(auto.getY() - 110) < 1e-9 && auto.getRotation() == 90, "nach unten");
            auto.turnLeft(450);
            check(auto.getRotation() == 0, "Winkel normiert");
        });
        test("Stift ist eine Figur: berührt, wird skaliert, zeichnet nur abgesetzt", () -> {
            World w = new World();
            Pen p = new Pen(100, 300);
            Rectangle wand = new Rectangle(200, 300, 10, 100);
            int schritte = 0;
            while (!p.touches(wand) && schritte < 1000) {
                p.forward(1);
                schritte++;
            }
            check(schritte > 80 && schritte < 95, "fährt bis zur Wand: " + schritte);
            check(p instanceof Shape, "Pen erbt von Shape");
            p.scale(2);
            p.up();
            p.forward(-20);
            check(!p.isDown(), "angehoben");
            p.remove();
            check(p.getWorld() == null, "entfernt");
            w.clear();
        });
        test("Ereignisse auch ohne Takt: Klick an die oberste Figur, Taste an alle", () -> {
            World w = new World();
            Klickzaehler unten = new Klickzaehler(100, 100);
            Klickzaehler oben = new Klickzaehler(110, 100);
            w.queueClick(105, 100);
            w.queueKey("space");
            waitFor(() -> oben.clicks == 1 && unten.lastKey.equals("space"));
            check(oben.clicks == 1 && unten.clicks == 0, "nur die oberste: " + oben.clicks + "/" + unten.clicks);
            check(oben.lastKey.equals("space") && unten.lastKey.equals("space"), "Taste an alle");
        });
        test("Klick geht an die innerste Figur, die onClick() überschreibt, sonst an ihre Gruppe", () -> {
            World w = new World();
            Group g = new Group(300, 300);
            Klickzaehler teil = new Klickzaehler(0, 0);
            g.add(teil);
            w.queueClick(300, 300);
            waitFor(() -> teil.clicks == 1);
            check(teil.clicks == 1, "Teil mit eigenem onClick() bekommt den Klick");
            KlickGruppe ampel = new KlickGruppe(500, 300);
            ampel.add(new Circle(0, 0, 20));
            w.queueClick(500, 300);
            waitFor(() -> ampel.clicks == 1);
            check(ampel.clicks == 1, "Gruppe aus einfachen Kreisen bekommt den Klick (Ampel)");
            KlickGruppe fenster = new KlickGruppe(200, 500);
            Button aus = new Button(0, 0, "Aus");
            fenster.add(aus);
            aus.setEnabled(false);
            w.queueClick(200, 500);
            Thread.sleep(150);
            check(fenster.clicks == 0, "ausgeschalteter Knopf meldet keinen Klick");
        });
        test("Ereignis-Aufträge sind protected und fehlen im BlueJ-Menü; Überschreiben wird trotzdem erkannt", () -> {
            for (java.lang.reflect.Method m : Circle.class.getMethods()) {
                check(!m.getName().equals("update") && !m.getName().equals("onClick") && !m.getName().equals("onKey"),
                    "öffentlich sichtbar: " + m.getName());
            }
            World w = new World();
            LeiseErbe k = new LeiseErbe(150, 150);
            w.queueClick(150, 150);
            waitFor(() -> k.clicks == 1);
            check(k.clicks == 1, "geerbtes protected onClick() wird erkannt: " + k.clicks);
        });
        test("Kurze Aufruffolge für den Debugger: Takt, Einzelschritt und Klick ohne Lambdas", () -> {
            World w = new World();
            Stapelschau t = new Stapelschau(250, 250);
            w.start();
            waitFor(() -> t.update != null);
            w.stop();
            check(t.update.equals("Stapelschau.update < World.deliver < World.step < World$Ticker.run"), "Takt: " + t.update);
            t.update = null;
            w.holdByToolbar();
            new WorldScene(w).step();
            waitFor(() -> t.update != null);
            check(t.update.equals("Stapelschau.update < World.deliver < World.step < World$SingleStep.run"), "Einzelschritt: " + t.update);
            w.start();
            w.stop();
            w.queueClick(250, 250);
            waitFor(() -> t.click != null);
            check(t.click.equals("Stapelschau.onClick < World.deliver < World$EventThread.run"), "Klick: " + t.click);
        });
        test("Farben stehen als Text in den Attributen (lesbar im BlueJ-Inspektor)", () -> {
            new World();
            Circle c = new Circle();
            java.lang.reflect.Field color = Shape.class.getDeclaredField("color");
            java.lang.reflect.Field border = Shape.class.getDeclaredField("borderColor");
            color.setAccessible(true);
            border.setAccessible(true);
            check(color.getType() == String.class, "Typ von color: " + color.getType());
            check("royalblue".equals(color.get(c)) && "none".equals(border.get(c)), "Standard: " + color.get(c) + "/" + border.get(c));
            c.setColor(" orange ");
            check("orange".equals(color.get(c)) && c.color() == Colors.parse("orange"), "orange: " + color.get(c));
            c.setColor(255, 140, 0);
            check("rgb(255, 140, 0)".equals(color.get(c)) && c.color() == 0xffff8c00, "rgb: " + color.get(c));
            c.setBorderColor("#FF8800");
            check("#FF8800".equals(border.get(c)) && c.borderColor() == 0xffff8800, "Rand: " + border.get(c));
            try {
                c.setColor("rot");
                check(false, "rot müsste abgelehnt werden");
            } catch (IllegalArgumentException e) {
                check(e.getMessage().contains("red") && "rgb(255, 140, 0)".equals(color.get(c)), "Meldung: " + e.getMessage());
            }
            Group g = new Group(100, 100);
            Circle teil = new Circle(0, 0, 10);
            g.add(teil);
            g.setColor("gold");
            check("gold".equals(color.get(teil)), "Gruppe färbt Teile: " + color.get(teil));
        });
        test("Fenster von außen geschlossen (BlueJ beim Übersetzen): die nächste Figur öffnet eine neue Welt", () -> {
            World alt = new World(300, 200);
            Circle vorher = new Circle();
            check(vorher.getWorld() == alt, "Figur in der alten Welt");
            alt.start();
            new WorldScene(alt).closed();
            check(!alt.isRunning(), "Takt der geschlossenen Welt läuft noch");
            Circle nachher = new Circle();
            World neu = nachher.getWorld();
            check(neu != alt && neu == World.getActive() && neu.getWidth() == 800, "keine neue Welt: " + neu);
        });
        test("Angehalten über die Bedienleiste: Ereignisse warten; stop() im Programm nicht", () -> {
            World w = new World();
            Klickzaehler k = new Klickzaehler(100, 100);
            w.start();
            w.holdByToolbar();
            w.queueClick(100, 100);
            Thread.sleep(150);
            check(k.clicks == 0, "angehalten: Klick muss warten");
            w.step();
            check(k.clicks == 1, "Einzelschritt stellt den Klick zu");
            w.start();
            w.stop();
            w.queueClick(100, 100);
            waitFor(() -> k.clicks == 2);
            check(k.clicks == 2, "nach stop() im Programm werden Klicks weiter gemeldet");
        });
        test("Keine Ereignisse, solange der Konstruktor einer eigenen Figur noch läuft", () -> {
            World w = new World();
            java.util.concurrent.CountDownLatch inside = new java.util.concurrent.CountDownLatch(1);
            Langsam[] made = new Langsam[1];
            Thread t = new Thread(() -> made[0] = new Langsam(400, 400, inside));
            t.start();
            inside.await();
            w.queueClick(400, 400);
            Thread.sleep(150);
            t.join();
            check(Langsam.calledEarly == 0, "onClick() während des Konstruktors");
            w.queueClick(400, 400);
            waitFor(() -> made[0].clicks == 1);
            check(made[0].clicks == 1, "danach schon");
        });
        test("Textfeld: Klick gibt die Tastatur, Tasten gehen nur noch dorthin", () -> {
            World w = new World();
            Klickzaehler spieler = new Klickzaehler(100, 100);
            TextField feld = new TextField(400, 300, 200);
            w.queueClick(400, 300);
            waitFor(feld::hasFocus);
            check(feld.hasFocus(), "Fokus nach Klick");
            for (char c : "Grüße".toCharArray()) {
                w.queueTyped(String.valueOf(c));
            }
            w.queueKey("w");
            waitFor(() -> feld.getText().equals("Grüße"));
            Thread.sleep(50);
            check(feld.getText().equals("Grüße"), "getippt: " + feld.getText());
            check(spieler.lastKey.isEmpty(), "Spielfigur hat die Taste gesehen: " + spieler.lastKey);
            w.queueKey("left");
            w.queueKey("backspace");
            w.queueTyped("s");
            w.queueKey("end");
            w.queueTyped("!");
            waitFor(() -> feld.getText().endsWith("!"));
            check(feld.getText().equals("Grüse!"), "bearbeitet: " + feld.getText());
            w.queueClick(700, 550);
            waitFor(() -> !feld.hasFocus());
            w.queueKey("w");
            waitFor(() -> spieler.lastKey.equals("w"));
            check(!feld.hasFocus() && spieler.lastKey.equals("w"), "Klick daneben gibt die Tastatur zurück");
            feld.setText(" 3,5 ");
            check(feld.isNumber() && feld.getNumber() == 3.5, "Zahl mit Komma");
            feld.setText("drei");
            expect(feld::getNumber, "keine Zahl");
            TextArea aus = new TextArea(400, 120, 300, 80);
            aus.append("eine sehr lange Zeile, die umgebrochen werden muss, weil sie nicht in die Breite passt");
            aus.append("zwei\ndrei");
            check(aus.getLineCount() == 3 && aus.getText().endsWith("zwei\ndrei"), aus.getText());
        });
        test("Inspektor zeigt Klasse, Lage und eigene Attribute", () -> {
            World w = new World();
            Klickzaehler k = new Klickzaehler(120, 80);
            k.lastKey = "x";
            java.util.List<String> lines = Inspector.describe(k, w);
            String all = String.join("\n", lines);
            check(all.contains("Klickzaehler  (erbt von Circle)"), all);
            check(all.contains("x = 120   y = 80"), all);
            check(all.contains("Radius = 20") && all.contains("clicks = 0") && all.contains("lastKey = \"x\""), all);
            check(Colors.name(Colors.parse("orange")).equals("orange") && Colors.name(0xff123456).equals("#123456"), "Farbnamen");
        });
        test("Fehlermeldungen für unsinnige Werte", () -> {
            new World();
            expect(() -> new Circle(0, 0, -5), "Der Radius muss größer als 0");
            expect(() -> new Rectangle(0, 0, 10, 0), "Die Höhe muss größer als 0");
            expect(() -> new World(50, 50), "zwischen 100 und 4000");
            expect(() -> World.pause(-1), "mindestens 0");
            expect(() -> Keyboard.isPressed("links"), "Meintest du \"left\"?");
            expect(() -> Keyboard.isPressed("pfeil"), "Erlaubt sind");
            expect(() -> new Picture(0, 0, "gibtsnicht.png"), "wurde nicht gefunden");
        });
        test("Tastatur und Maus", () -> {
            Keyboard.key("left", true);
            check(Keyboard.isPressed("left") && Keyboard.isPressed("LEFT"), "gedrückt");
            check(Keyboard.getLastKey().equals("left") && Keyboard.getLastKey().isEmpty(), "letzte Taste einmal");
            Keyboard.key("left", false);
            check(!Keyboard.isPressed("left"), "losgelassen");
            Mouse.moved(null, 10, 20);
            Mouse.button(null, true);
            check(!Mouse.wasClicked(), "erst beim Loslassen");
            Mouse.button(null, false);
            check(Mouse.wasClicked() && !Mouse.wasClicked(), "Klick einmal");
            check(Mouse.getX() == 10 && Mouse.getY() == 20, "Position");
        });
        test("Text und Bild haben eine Größe", () -> {
            new World();
            Text t = new Text(100, 100, "Hallo");
            Circle near = new Circle(100 + 20, 100, 2);
            check(t.touches(near), "Text berührt");
            Picture p = new Picture();
            check(p.getWidth() == 96, "Logo 96 Pixel");
        });
        test("ArrayView zeigt das Feld", () -> {
            new World();
            int[] a = {5, 2, 8, -3};
            ArrayView v = new ArrayView(a);
            check(v.size() == 8, "4 Balken und 4 Beschriftungen, war " + v.size());
            a[0] = 1;
            v.refresh();
            v.mark(0, 3);
            expect(() -> v.highlight(4), "außerhalb des Feldes");
        });
        test("Fenster: unverändertes Bild wird erkannt, jede Änderung auch", () -> {
            World w = new World(400, 300);
            Circle c = new Circle(100, 100, 20);
            Text t = new Text(200, 50, "Hallo");
            Triangle tri = new Triangle(300, 200, 40, 40);
            WorldScene scene = new WorldScene(w);
            check(sprout.java2d.RecordingProbe.unchangedIsSame(scene), "ohne Änderung gleich");
            check(sprout.java2d.RecordingProbe.noticesChange(scene, () -> c.moveBy(0.001, 0)), "kleinste Verschiebung");
            check(sprout.java2d.RecordingProbe.noticesChange(scene, () -> c.setColor("red")), "Farbe");
            check(sprout.java2d.RecordingProbe.noticesChange(scene, () -> t.setText("Hallo!")), "Text");
            check(sprout.java2d.RecordingProbe.noticesChange(scene, () -> tri.turnLeft(1)), "Drehung");
            check(sprout.java2d.RecordingProbe.noticesChange(scene, () -> w.setBackground("black")), "Hintergrund");
            check(sprout.java2d.RecordingProbe.noticesChange(scene, () -> new Line(0, 0, 10, 10)), "neue Figur");
            check(sprout.java2d.RecordingProbe.noticesChange(scene, () -> tri.setVisible(false)), "unsichtbar");
        });
        test("Takt: nach stop() und start() nicht schneller", () -> {
            World w = new World();
            Zaehler z = new Zaehler();
            w.setSpeed(100);
            w.start();
            for (int i = 0; i < 5; i++) {
                w.stop();
                w.start();
            }
            Thread.sleep(200);
            int before = z.updates;
            Thread.sleep(1000);
            int perSecond = z.updates - before;
            w.stop();
            check(perSecond > 50 && perSecond < 130, "etwa 100 Takte pro Sekunde, waren " + perSecond);
        });
        test("Takt: kein update(), solange der Konstruktor läuft", () -> {
            World w = new World();
            w.start();
            LangsamerZaehler z = new LangsamerZaehler();
            waitFor(() -> z.updates > 0);
            w.stop();
            check(!LangsamerZaehler.calledEarly, "update() kam vor dem Ende des Konstruktors");
            check(z.updates > 0, "danach läuft update()");
        });
        test("Drehwinkel bleibt unter 360", () -> {
            new World();
            Circle c = new Circle();
            c.turnRight(0.3);
            c.turnLeft(0.1);
            c.turnLeft(0.2);
            check(c.getRotation() == 0, "war " + c.getRotation());
            c.turnLeft(90);
            check(c.getRotation() == 270, "war " + c.getRotation());
        });
        test("Verstecktes Textfeld bekommt keine Tasten", () -> {
            World w = new World();
            Group maske = new Group();
            TextField feld = new TextField(0, 0, 200);
            maske.add(feld);
            Klickzaehler figur = new Klickzaehler(100, 100);
            WorldScene scene = new WorldScene(w);
            feld.focus();
            scene.key("left", true);
            waitFor(() -> !Keyboard.isPressed("left"));
            check(!Keyboard.isPressed("left") && figur.lastKey.isEmpty(), "sichtbar: nur das Feld bekommt die Taste");
            maske.setVisible(false);
            check(!feld.hasFocus(), "unsichtbar: keine Tastatur");
            scene.key("right", true);
            scene.typed('x');
            waitFor(() -> figur.lastKey.equals("right"));
            check(Keyboard.isPressed("right") && figur.lastKey.equals("right"), "versteckt: das Programm bekommt die Taste");
            check(feld.isEmpty(), "das versteckte Feld bleibt leer");
            maske.setVisible(true);
            check(feld.hasFocus(), "wieder sichtbar: das Feld hat die Tastatur zurück");
            scene.key("right", false);
        });
        test("Textfeld: langer Text wird vollständig eingefügt", () -> {
            World w = new World();
            TextField feld = new TextField(100, 100, 200);
            feld.focus();
            WorldScene scene = new WorldScene(w);
            scene.pasted("a\r\nb\tc" + "x".repeat(400));
            waitFor(() -> !feld.isEmpty());
            check(feld.getText().equals("a b c" + "x".repeat(400)), "Länge " + feld.getText().length());
            scene.pasted("y".repeat(200));
            waitFor(() -> feld.getText().length() == 500);
            check(feld.getText().length() == 500, "höchstens 500 Zeichen");
        });
        test("Textfeld: isNumber() erkennt nur gewöhnliche Zahlen", () -> {
            new World();
            TextField feld = new TextField(100, 100, 200);
            for (String zahl : new String[] {"12", "-3,5", "+7", "0.25", ",5", "3.", " 42 ", "1e3"}) {
                feld.setText(zahl);
                check(feld.isNumber(), zahl + " ist eine Zahl");
                feld.getNumber();
            }
            for (String keine : new String[] {"", "5d", "2f", "NaN", "Infinity", "0x1p3", "1.000,5", "abc", "-"}) {
                feld.setText(keine);
                check(!feld.isNumber(), keine + " ist keine Zahl");
                expect(feld::getNumber, "das ist keine Zahl");
            }
        });
        test("Tastatur: Entf, Pos1 und Ende; losgelassen, wenn das Fenster die Tastatur verliert", () -> {
            World w = new World();
            WorldScene scene = new WorldScene(w);
            for (String key : new String[] {"delete", "home", "end"}) {
                scene.key(key, true);
                check(Keyboard.isPressed(key), key);
            }
            scene.mouseButton(true);
            Mouse.wasClicked();
            scene.inputLost();
            check(!Keyboard.isPressed("delete") && !Keyboard.isPressed("end"), "alle Tasten losgelassen");
            check(!Mouse.isPressed() && !Mouse.wasClicked(), "Maustaste losgelassen, aber kein Klick");
            expect(() -> Keyboard.isPressed("entf"), "Meintest du \"delete\"?");
            expect(() -> Keyboard.isPressed(" "), "Meintest du \"space\"?");
        });
        test("Ansicht baut ihre Figuren in ihrer eigenen Welt", () -> {
            World first = new World();
            sprout.viz.QueueView view = new sprout.viz.QueueView(new java.util.ArrayDeque<>(java.util.List.of(1, 2, 3)));
            World second = new World();
            synchronized (World.LOCK) {
                new WorldScene(first).paint(new NullPainter());
            }
            check(view.size() > 0, "die Ansicht zeigt etwas");
            check(second.allShapes().isEmpty(), "nichts davon in der zweiten Welt");
            check(World.getActive() == second, "aktiv bleibt die zweite Welt");
        });
        test("Ansicht: endloses toString() hält das Zeichnen nicht auf", () -> {
            World w = new World();
            java.util.Stack<Object> stack = new java.util.Stack<>();
            stack.push(new Object() {
                @Override
                public String toString() {
                    return "ich bin " + this;
                }
            });
            sprout.viz.StackView view = new sprout.viz.StackView(stack);
            synchronized (World.LOCK) {
                new WorldScene(w).paint(new NullPainter());
            }
            check(view.size() > 0, "die Ansicht zeigt trotzdem etwas");
        });
        test("Fehler in update() steht in der Bedienleiste", () -> {
            World w = new World();
            Kaputt kaputt = new Kaputt();
            WorldScene scene = new WorldScene(w);
            java.io.PrintStream err = System.err;
            System.setErr(new java.io.PrintStream(java.io.OutputStream.nullOutputStream()));
            try {
                w.start();
                waitFor(() -> scene.problem() != null);
            } finally {
                System.setErr(err);
            }
            check("Fehler in Kaputt – siehe Terminal".equals(scene.problem()), "war " + scene.problem());
            kaputt.remove();
            w.start();
            check(scene.problem() == null, "nach dem Neustart ist die Meldung weg");
            w.stop();
        });
        test("NaN und unendlich werden erklärt", () -> {
            new World();
            Circle c = new Circle(10, 20, 5);
            expect(() -> c.moveTo(0.0 / 0, 5), "Die Stelle (NaN|5.0) gibt es nicht");
            expect(() -> c.moveBy(1 / 0.0, 0), "beim Teilen durch 0");
            expect(() -> c.forward(0.0 / 0), "gibt es nicht");
            expect(() -> c.turnLeft(0.0 / 0), "Der Winkel");
            expect(() -> c.scale(1 / 0.0), "Der Faktor");
            expect(() -> new Circle(1, 1, 1 / 0.0), "Der Radius");
            expect(() -> new Circle(0.0 / 0, 1, 1), "gibt es nicht");
            check(c.getX() == 10 && c.getY() == 20 && c.getRotation() == 0, "die Figur bleibt, wie sie war");
            expect(() -> c.setColor(""), "leerer Text");
        });
        test("Text: mehrere Zeilen und einzelnes Zeichen", () -> {
            World w = new World();
            Text t = new Text(100, 100, "eins\nzwei\ndrei");
            List<String> drawn = new ArrayList<>();
            synchronized (World.LOCK) {
                new WorldScene(w).paint(new NullPainter() {
                    @Override
                    public void text(String text, double size, int argb) {
                        drawn.add(text);
                    }
                });
            }
            check(drawn.equals(List.of("eins", "zwei", "drei")), "war " + drawn);
            check(t.contains(100, 70) && !new Text(300, 100, "eins").contains(300, 70), "drei Zeilen sind höher als eine");
            t.setText('a');
            check(t.getText().equals("a"), "war " + t.getText());
        });
        test("Ausgabebereich: sehr lange Zeile bremst das Zeichnen nicht", () -> {
            World w = new World();
            TextArea area = new TextArea(400, 300, 300, 200);
            area.append("wort ".repeat(400));
            NullPainter painter = new NullPainter();
            long nanos = 0;
            synchronized (World.LOCK) {
                for (int i = 0; i < 30; i++) {
                    long start = System.nanoTime();
                    w.paint(painter);
                    nanos = System.nanoTime() - start;
                }
            }
            check(nanos < 10_000_000, "letztes Bild " + nanos / 1e6 + " ms");
            check(area.getLineCount() == 1, "Umbrüche durch die Breite zählen nicht");
        });
        test("Lange Spur des Stifts: Zwischenbild zeigt dasselbe wie direktes Zeichnen", () -> {
            World w = new World(300, 200);
            Pen pen = new Pen();
            for (int i = 0; i < 1500; i++) {
                pen.moveTo(150 + 140 * Math.cos(i * 0.1), 100 + 90 * Math.sin(i * 0.13));
            }
            check(sprout.java2d.RecordingProbe.traceLayerDifference(new WorldScene(w), () -> {
                pen.setColor("red");
                pen.moveTo(20, 20);
            }) <= 3, "nach neuen Linien");
            check(sprout.java2d.RecordingProbe.traceLayerDifference(new WorldScene(w), () -> {
                w.clear();
                Pen fresh = new Pen();
                for (int i = 0; i < 600; i++) {
                    fresh.moveTo(i % 300, i % 200);
                }
            }) <= 3, "nach clear() und einer neuen Spur");
        });
        test("clear() leert die Welt", () -> {
            World w = new World();
            Circle c = new Circle();
            new Pen().forward(100);
            w.clear();
            check(c.getWorld() == null, "Figur entfernt");
        });

        if (out != null) {
            pictures(out);
        }

        System.out.println();
        System.out.println(passed + " Tests bestanden, " + FAILED.size() + " fehlgeschlagen.");
        for (String f : FAILED) {
            System.out.println("  FEHLER: " + f);
        }
        System.exit(FAILED.isEmpty() ? 0 : 1);
    }

    /** Bilder zum Ansehen: alle Figuren, Gruppe, Stift, ArrayView. */
    private static void pictures(String dir) {
        World w = new World(800, 600);
        w.setBackground("#f4f1ea");
        new Text(400, 30, "Sprout – alle Figuren").setSize(28);
        Circle c = new Circle(90, 130, 50);
        c.setBorderColor("navy");
        Rectangle r = new Rectangle(240, 130, 120, 70);
        r.turnRight(15);
        new Triangle(390, 130, 100, 90);
        Line l = new Line(470, 90, 560, 170);
        l.setColor("crimson");
        new Picture(660, 130, "sprout:logo.png");
        Group schneemann = new Group(150, 400);
        Circle bauch = new Circle(0, 60, 55);
        Circle brust = new Circle(0, -20, 40);
        Circle kopf = new Circle(0, -85, 28);
        schneemann.add(bauch);
        schneemann.add(brust);
        schneemann.add(kopf);
        schneemann.setColor("white");
        schneemann.setBorderColor("slategray");
        Triangle nase = new Triangle(14, -85, 10, 26);
        nase.rotateTo(90);
        nase.setColor("orange");
        schneemann.add(nase);
        schneemann.turnLeft(10);
        Pen p = new Pen(330, 420);
        p.setColor("darkgreen");
        p.setWidth(3);
        for (int i = 0; i < 36; i++) {
            p.forward(90);
            p.turnRight(170);
        }
        int[] a = {7, 3, 9, 1, 6, 4, 8, 2, 5};
        World w2 = w;
        ArrayView v = new ArrayView(a);
        v.scale(0.38);
        v.moveTo(640, 420);
        v.mark(1, 3);
        v.highlight(6);
        w2.snapshot(dir + "/alle-figuren.png");

        World ball = new World(400, 300);
        ball.setBackground("black");
        for (int i = 0; i < 12; i++) {
            Circle b = new Circle(30 + i * 30, 150 + 80 * Math.sin(i * 0.7), 12);
            b.setColor(40 + i * 18, 120, 255 - i * 15);
        }
        ball.snapshot(dir + "/farben.png");
    }

    // ------------------------------------------------------------------

    static final class LockProbe extends Circle {
        int calls;
        boolean heldLock;

        LockProbe() {
            super(10, 10, 5);
        }

        @Override
        public void update() {
            calls++;
            heldLock |= Thread.holdsLock(World.LOCK);
        }
    }

    static final class Counter extends Circle {
        int count;

        Counter() {
            super(10, 10, 5);
        }

        @Override
        public void update() {
            count++;
        }
    }

    static class Leise extends Circle {
        int clicks;

        Leise(double x, double y) {
            super(x, y, 20);
        }

        @Override
        protected void onClick() {
            clicks++;
        }
    }

    static final class LeiseErbe extends Leise {
        LeiseErbe(double x, double y) {
            super(x, y);
        }
    }

    static final class Stapelschau extends Circle {
        volatile String update;
        volatile String click;

        Stapelschau(double x, double y) {
            super(x, y, 20);
        }

        static String folge() {
            StringBuilder sb = new StringBuilder();
            StackTraceElement[] st = Thread.currentThread().getStackTrace();
            for (int i = 2; i < st.length; i++) {
                String c = st[i].getClassName();
                sb.append(i > 2 ? " < " : "").append(c.substring(c.lastIndexOf('.') + 1)).append('.').append(st[i].getMethodName());
            }
            return sb.toString().replace("Tests$", "");
        }

        @Override
        public void update() {
            if (update == null) {
                update = folge();
            }
        }

        @Override
        public void onClick() {
            click = folge();
        }
    }

    static final class KlickGruppe extends Group {
        int clicks;

        KlickGruppe(double x, double y) {
            super(x, y);
        }

        @Override
        public void onClick() {
            clicks++;
        }
    }

    static final class Langsam extends Circle {
        static int calledEarly;
        int clicks;
        private String name;

        Langsam(double x, double y, java.util.concurrent.CountDownLatch inside) {
            super(x, y, 30);
            inside.countDown();
            try {
                Thread.sleep(400);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            name = "fertig";
        }

        @Override
        public void onClick() {
            if (name == null) {
                calledEarly++;
            }
            clicks++;
        }
    }

    static final class Klickzaehler extends Circle {
        int clicks;
        String lastKey = "";

        Klickzaehler(double x, double y) {
            super(x, y, 20);
        }

        @Override
        public void onClick() {
            clicks++;
        }

        @Override
        public void onKey(String key) {
            lastKey = key;
        }
    }

    static final class Kaputt extends Circle {
        @Override
        public void update() {
            throw new IllegalStateException("Absicht");
        }
    }

    static final class Zaehler extends Circle {
        volatile int updates;

        @Override
        public void update() {
            updates++;
        }
    }

    static final class LangsamerZaehler extends Circle {
        static volatile boolean calledEarly;
        volatile int updates;
        private String name;

        LangsamerZaehler() {
            World.pause(300);
            name = "fertig";
        }

        @Override
        public void update() {
            if (name == null) {
                calledEarly = true;
            }
            updates++;
        }
    }

    /** Zeichnet nichts; für Tests, die nur wissen wollen, was beim Zeichnen passiert. */
    static class NullPainter implements sprout.spi.Painter {
        @Override public void push() { }
        @Override public void pop() { }
        @Override public void transform(double x, double y, double rotationDegrees, double scale) { }
        @Override public void fillEllipse(double radiusX, double radiusY, int argb) { }
        @Override public void strokeEllipse(double radiusX, double radiusY, double width, int argb) { }
        @Override public void fillPolygon(double[] xs, double[] ys, int argb) { }
        @Override public void strokePolygon(double[] xs, double[] ys, double width, int argb) { }
        @Override public void line(double x1, double y1, double x2, double y2, double width, int argb) { }
        @Override public void text(String text, double size, int argb) { }
        @Override public void image(sprout.spi.ImageHandle image) { }
    }

    static final class Pauser extends Circle {
        @Override
        public void update() {
            World.pause(10);
        }
    }

    interface Body {
        void run() throws Exception;
    }

    private static void test(String name, Body body) {
        try {
            body.run();
            passed++;
            System.out.println("ok      " + name);
        } catch (Throwable t) {
            FAILED.add(name + ": " + t);
            System.out.println("FEHLER  " + name + ": " + t);
        }
    }

    interface Cond {
        boolean ok() throws Exception;
    }

    private static void waitFor(Cond c) throws Exception {
        long end = System.currentTimeMillis() + 2000;
        while (!c.ok() && System.currentTimeMillis() < end) {
            Thread.sleep(10);
        }
    }

    private static void check(boolean condition, String what) {
        if (!condition) {
            throw new AssertionError(what);
        }
    }

    private static void expect(Body body, String messagePart) {
        try {
            body.run();
        } catch (Exception e) {
            if (e.getMessage() == null || !e.getMessage().contains(messagePart)) {
                throw new AssertionError("Meldung passt nicht: \"" + e.getMessage() + "\" (erwartet: " + messagePart + ")");
            }
            return;
        }
        throw new AssertionError("keine Ausnahme (erwartet: " + messagePart + ")");
    }
}
