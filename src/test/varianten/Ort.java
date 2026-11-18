/** Ohne eigenes toString(): Die Ansicht soll trotzdem einen lesbaren Namen zeigen. */
public class Ort {
    private String name;

    public Ort(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }
}
