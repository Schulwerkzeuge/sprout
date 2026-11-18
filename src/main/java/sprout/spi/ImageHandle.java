package sprout.spi;

/** Ein von der Zeichentechnik geladenes Bild. Intern; Lernende benutzen die Klasse Picture. */
public final class ImageHandle {

    private final int width;
    private final int height;
    private final Object nativeImage;

    public ImageHandle(int width, int height, Object nativeImage) {
        this.width = width;
        this.height = height;
        this.nativeImage = nativeImage;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public Object nativeImage() {
        return nativeImage;
    }
}
