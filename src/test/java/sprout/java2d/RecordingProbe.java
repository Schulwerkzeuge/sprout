package sprout.java2d;

import sprout.spi.Scene;

/** Für sprout.Tests: Zugang zur paketinternen Aufzeichnung der Zeichenbefehle. */
public final class RecordingProbe {

    private RecordingProbe() {
    }

    /** Ob zwei Aufzeichnungen ohne Änderung dazwischen als gleich gelten. */
    public static boolean unchangedIsSame(Scene scene) {
        Recording first = new Recording();
        Recording second = new Recording();
        first.record(scene);
        second.record(scene);
        return first.sameAs(second);
    }

    /** Ob die Aufzeichnung bemerkt, dass change das Bild verändert. */
    public static boolean noticesChange(Scene scene, Runnable change) {
        Recording before = new Recording();
        Recording after = new Recording();
        before.record(scene);
        change.run();
        after.record(scene);
        return !before.sameAs(after);
    }
}
