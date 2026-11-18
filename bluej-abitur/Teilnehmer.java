/** Ein angemeldeter Chat-Teilnehmer: IP, Port und Name. Kein Sprout. */
public class Teilnehmer {

    private String ip;
    private int port;
    private String name;

    public Teilnehmer(String pIP, int pPort, String pName) {
        ip = pIP;
        port = pPort;
        name = pName;
    }

    public String getIP() {
        return ip;
    }

    public int getPort() {
        return port;
    }

    public String getName() {
        return name;
    }

    public String toString() {
        return name;
    }
}
