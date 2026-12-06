package game.data;

import game.interactor.gameModel.core.Texture;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.JarURLConnection;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.jar.JarFile;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Data access component responsible for loading texture resources
 * and constructing {@link Texture} objects.
 *
 * <p>Each texture is represented by a directory containing one or
 * more PNG images. Each image follows the naming convention:
 *
 * <pre>
 *     index-duration.png
 * </pre>
 *
 * <p>For example, {@code 001-5.png} represents the second image
 * of an animation and remains active for five ticks.
 *
 * <p>Images are loaded in ascending index order. Animation playback,
 * frame switching, and resetting are handled by {@link Texture},
 * rather than this factory.
 */
public class TextureFactory implements LoadTextureBoundary {
    private static final long serialVersionUID = 1L;

    /**
     * Matches a texture filename and captures its frame index
     * and duration in ticks.
     */
    private static final Pattern FRAME_PATTERN =
            Pattern.compile("([0-9]+)-([0-9]+)\\.png");

    /**
     * The frames of every directory loaded so far, so that the same
     * images are not read again for each new entity.
     */
    private static final Map<String, List<Texture.Frame>> LOADED = new ConcurrentHashMap<>();

    /**
     * Metadata extracted from a texture resource filename.
     *
     * @param index the position of the image in the animation
     * @param duration the number of ticks the image remains active
     * @param filename the original resource filename
     */
    private record FrameFile(int index, int duration, String filename) {
    }

    /**
     * Loads all animation frames from the specified resource directory
     * and constructs a new texture.
     *
     * <p>The path is relative to the classpath resource root.
     * For example:
     *
     * <pre>
     * textures/topdown/player/rest
     * </pre>
     *
     * <p>Each invocation returns an independent texture with its own
     * animation playback state.
     *
     * @param texturePath the classpath directory containing the images
     * @param width the logical rendering width of the texture
     * @param height the logical rendering height of the texture
     * @return a new texture initialized to its first animation frame
     * @throws IllegalArgumentException if the directory does not exist,
     *         contains no frames, or contains invalid frame metadata
     * @throws UncheckedIOException if an image or directory cannot be read
     */
    @Override
    public Texture loadTexture(String texturePath, int width, int height) {
        Objects.requireNonNull(texturePath, "Texture path cannot be null");

        // Normalize the resource path.
        String path = texturePath.replaceAll("^/+|/+$", "");

        if (path.isBlank()) {
            throw new IllegalArgumentException("Texture path cannot be empty");
        }

        return new Texture(LOADED.computeIfAbsent(path, this::loadFrames), width, height);
    }

    /** Reads the images in a directory, in the order they are played. */
    private List<Texture.Frame> loadFrames(String path) {
        URL directory = getClass().getResource("/" + path);

        if (directory == null) {
            throw new IllegalArgumentException(
                    "Texture directory not found: " + path);
        }

        try {
            List<FrameFile> frameFiles = new ArrayList<>();

            // Extract animation metadata from each PNG filename.
            for (String filename : listFiles(directory, path)) {
                if (!filename.toLowerCase(Locale.ROOT).endsWith(".png")) {
                    continue;
                }

                frameFiles.add(parseFrameFile(filename));
            }

            if (frameFiles.isEmpty()) {
                throw new IllegalArgumentException(
                        "No texture frames found in: " + path);
            }

            // Sort numerically by frame index, rather than filename.
            frameFiles.sort(Comparator.comparingInt(FrameFile::index));

            List<Texture.Frame> frames = new ArrayList<>();
            int previousIndex = -1;

            for (FrameFile frameFile : frameFiles) {
                if (frameFile.index() == previousIndex) {
                    throw new IllegalArgumentException(
                            "Duplicate texture frame index: "
                                    + frameFile.index() + " in " + path);
                }

                String imagePath = path + "/" + frameFile.filename();

                BufferedImage image = loadImage(imagePath);

                frames.add(new Texture.Frame(
                        image, frameFile.duration()));

                previousIndex = frameFile.index();
            }

            return frames;

        } catch (IOException e) {
            throw new UncheckedIOException(
                    "Failed to load texture: " + path, e);
        }
    }

    /**
     * Extracts the animation index and duration from a PNG filename.
     *
     * @param filename the filename to parse
     * @return the animation metadata associated with the image
     * @throws IllegalArgumentException if the filename does not follow
     *         the required convention or its duration is not positive
     */
    private FrameFile parseFrameFile(String filename) {
        Matcher matcher = FRAME_PATTERN.matcher(filename);

        if (!matcher.matches()) {
            throw new IllegalArgumentException(
                    "Invalid texture filename: " + filename);
        }

        int index = Integer.parseInt(matcher.group(1));
        int duration = Integer.parseInt(matcher.group(2));

        if (duration <= 0) {
            throw new IllegalArgumentException(
                    "Frame duration must be positive: " + filename);
        }

        return new FrameFile(index, duration, filename);
    }

    /**
     * Loads and decodes a single image from the classpath.
     *
     * @param imagePath the classpath-relative image path
     * @return the decoded image
     * @throws IOException if the resource is missing or cannot be decoded
     */
    private BufferedImage loadImage(String imagePath) throws IOException {
        try (InputStream input =
                     getClass().getResourceAsStream("/" + imagePath)) {

            if (input == null) {
                throw new IOException(
                        "Image resource not found: " + imagePath);
            }

            BufferedImage image = ImageIO.read(input);

            if (image == null) {
                throw new IOException(
                        "Failed to decode image: " + imagePath);
            }

            return drawable(image);
        }
    }

    /**
     * Copies an image into the format Java draws fastest. Images are decoded
     * in whatever format their file has, and drawing most of those is slow,
     * and makes threads that draw at the same time wait for each other.
     */
    private static BufferedImage drawable(BufferedImage image) {
        if (image.getType() == BufferedImage.TYPE_INT_ARGB) {
            return image;
        }
        int width = image.getWidth();
        int height = image.getHeight();
        BufferedImage copy = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        copy.setRGB(0, 0, width, height,
                image.getRGB(0, 0, width, height, null, 0, width), 0, width);
        return copy;
    }

    /**
     * Lists the files directly inside a texture resource directory.
     *
     * <p>Supports both unpackaged resources during development
     * and resources packaged inside a JAR with directory entries.
     *
     * @param directory the URL of the resource directory
     * @param resourcePath the classpath-relative directory path
     * @return the filenames directly inside the directory
     * @throws IOException if the directory cannot be accessed
     */
    private List<String> listFiles(
            URL directory, String resourcePath) throws IOException {

        if ("file".equals(directory.getProtocol())) {
            try {
                Path path = Path.of(directory.toURI());

                try (Stream<Path> files = Files.list(path)) {
                    return files
                            .filter(Files::isRegularFile)
                            .map(file -> file.getFileName().toString())
                            .toList();
                }
            } catch (URISyntaxException e) {
                throw new IOException(
                        "Invalid resource directory URL: " + directory, e);
            }
        }

        if ("jar".equals(directory.getProtocol())) {
            JarURLConnection connection =
                    (JarURLConnection) directory.openConnection();

            connection.setUseCaches(false);

            String prefix = resourcePath + "/";

            try (JarFile jar = connection.getJarFile()) {
                return jar.stream()
                        .filter(entry -> !entry.isDirectory())
                        .map(entry -> entry.getName())
                        .filter(name -> name.startsWith(prefix))
                        .map(name -> name.substring(prefix.length()))
                        .filter(name -> !name.contains("/"))
                        .toList();
            }
        }

        throw new IOException(
                "Unsupported resource protocol: "
                        + directory.getProtocol());
    }
}