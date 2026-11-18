/** Schlange im Abiturstil: kein Sprout, nur die Klasse Queue. */
public class Wartezimmer {

    private Queue<Patient> wartende;

    public Wartezimmer() {
        wartende = new Queue<Patient>();
    }

    public void kommtAn(String pName) {
        wartende.enqueue(new Patient(pName));
    }

    public Patient naechsterBitte() {
        Patient p = wartende.front();
        wartende.dequeue();
        return p;
    }
}
