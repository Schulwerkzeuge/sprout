/** Ein Patient im Wartezimmer. toString() legt fest, wie er in Ausgaben und Ansichten erscheint. */
public class Patient {

    private String name;

    public Patient(String pName) {
        name = pName;
    }

    public String getName() {
        return name;
    }

    @Override
    public String toString() {
        return name;
    }
}
