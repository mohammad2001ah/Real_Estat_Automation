package base;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;

/** Tiny synthetic valid PNG files, generated in a private temp directory. */
public final class TestImages implements AutoCloseable {
    private final Path directory;
    private final List<Path> files = new ArrayList<>();
    public TestImages(int count) throws IOException {
        directory = Files.createTempDirectory("qa010-images-");
        try {
            for (int i = 0; i < count; i++) {
                BufferedImage image = new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB);
                image.setRGB(0, 0, (i + 1) * 1000);
                Path file = directory.resolve("qa010-" + i + ".png");
                files.add(file);
                if (!ImageIO.write(image, "png", file.toFile())) throw new IOException("PNG writer unavailable");
            }
        } catch (IOException e) {
            try { close(); } catch (IOException cleanup) { e.addSuppressed(cleanup); }
            throw e;
        }
    }
    public List<Path> paths() { return List.copyOf(files); }
    @Override public void close() throws IOException {
        for (Path file : files) Files.deleteIfExists(file);
        Files.deleteIfExists(directory);
    }
}
