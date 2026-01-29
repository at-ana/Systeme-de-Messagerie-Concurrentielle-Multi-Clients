import java.io.Serializable;

// COURSE: Serialization - Allows this object to be sent over network
public class ImageContent implements Serializable {
    private String filename;
    private String asciiArt; // Simulating the image visual

    public ImageContent(String filename, String asciiArt) {
        this.filename = filename;
        this.asciiArt = asciiArt;
    }

    @Override
    public String toString() {
        return "[IMAGE: " + filename + "]\n" + asciiArt;
    }
}