import java.util.ArrayList;

import sprout.*;

/**
 * Eine kreisförmige Straße mit Autos. Sie misst das Durchschnittstempo.
 * Pfeil hoch/runter ändert, wie oft die Autos trödeln.
 */
public class Ringstrasse extends Group {

    private ArrayList<Auto> autos = new ArrayList<>();
    private double radius;
    private double troedeln = 0.01;
    private Text anzeige;

    public Ringstrasse(double x, double y, double radius, int anzahlAutos) {
        super(x, y);
        this.radius = radius;
        Circle asphalt = new Circle(0, 0, radius + 16);
        asphalt.setColor("dimgray");
        add(asphalt);
        Circle innen = new Circle(0, 0, radius - 16);
        innen.setColor("#7cb342");
        add(innen);
        anzeige = new Text(x, y, "");
        anzeige.setSize(18);
        for (int i = 0; i < anzahlAutos; i++) {
            autos.add(new Auto(this, i * getLaenge() / anzahlAutos));
        }
    }

    /** Die Anfrage liefert die freie Strecke bis zum nächsten Auto davor. */
    public double abstandZumVordermann(Auto auto) {
        double kleinste = getLaenge();
        for (Auto anderes : autos) {
            if (anderes != auto) {
                double d = anderes.getPosition() - auto.getPosition();
                if (d <= 0) {
                    d = d + getLaenge();
                }
                kleinste = Math.min(kleinste, d);
            }
        }
        return kleinste - auto.getWidth();
    }

    @Override
    public void update() {
        double summe = 0;
        int stehend = 0;
        for (Auto a : autos) {
            summe = summe + a.getKmh();
            if (a.getKmh() < 3) {
                stehend++;
            }
        }
        anzeige.setText(String.format("Ø %.0f km/h  ·  %d stehen  ·  trödeln %.1f %%",
            summe / autos.size(), stehend, troedeln * 100));
    }

    @Override
    public void onKey(String key) {
        if (key.equals("up")) {
            troedeln = Math.min(0.2, troedeln + 0.005);
        }
        if (key.equals("down")) {
            troedeln = Math.max(0, troedeln - 0.005);
        }
    }

    public double getRadius() {
        return radius;
    }

    public double getLaenge() {
        return 2 * Math.PI * radius;
    }

    public double getTroedelwahrscheinlichkeit() {
        return troedeln;
    }
}
