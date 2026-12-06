package game.interactor.gameModel.core;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Objects;

/**
 * A looping animation with explicit drawing dimensions in pixels.
 * Each ordered entry associates an image with its duration in game ticks, equivalent to an
 * ordered image-to-duration mapping. A list also allows the same image to occur more than once.
 * Images are shared without copying and must not be repainted after loading.
 *
 * <p>Playback is mutable and should be advanced by the game thread. A render snapshot should
 * capture the current image in a separate single-image Texture rather than share this animation.
 */
public class Texture {

    /** One image and the positive number of ticks for which it remains current. */
    public record Frame(BufferedImage image, int durationTicks) {
        public Frame {
            Objects.requireNonNull(image, "image");
            if (durationTicks <= 0) {
                throw new IllegalArgumentException("durationTicks must be positive");
            }
        }
    }

    private final List<Frame> frames;
    private BufferedImage image;
    private final int width, height;
    private int frameIndex;
    // Number of ticks elapsed on the current image; zero at its first frame.
    private int tickcount;

    /** Creates a static texture; ticking it always leaves the same image current. */
    public Texture(BufferedImage image, int width, int height) {
        this(List.of(new Frame(image, 1)), width, height);
    }

    /**
     * Creates an animation in the supplied playback order, starting at the first image's first tick.
     * The list is copied; its images are shared. For example, an asset named 000-5.png becomes
     * the first entry with durationTicks = 5. Width and height are drawing dimensions, independent
     * of the source images' sizes.
     *
     * @throws IllegalArgumentException if frames is empty
     * @throws NullPointerException if frames or any entry is null
     */
    public Texture(List<Frame> frames, int width, int height) {
        this.frames = List.copyOf(frames);
        if (this.frames.isEmpty()) {
            throw new IllegalArgumentException("an animation needs at least one frame");
        }
        this.width = width;
        this.height = height;
        reset();
    }
    
    /**
     * Creates the same animation, played from its start, drawn at another size.
     *
     * @param animation the animation
     * @param width the drawing width in pixels
     * @param height the drawing height in pixels
     */
    public Texture(Texture animation, int width, int height) {
        this(animation.frames, width, height);
    }

    /** Returns the same animation, played from its start independently of this one. */
    public Texture copy() {
        return new Texture(frames, width, height);
    }

    /**
     * Returns the same animation turned about its middle, played from its start. Each image keeps
     * its size: what is turned past its corners is cut off.
     *
     * @param radians how far to turn it, anticlockwise as the picture is seen
     */
    public Texture rotated(double radians) {
        List<Frame> turned = frames.stream()
                .map(frame -> new Frame(rotate(frame.image(), radians), frame.durationTicks()))
                .toList();
        return new Texture(turned, width, height);
    }

    private static BufferedImage rotate(BufferedImage image, double radians) {
        BufferedImage turned = new BufferedImage(
                image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = turned.createGraphics();
        graphics.setRenderingHint(
                RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        // An image's y runs down, so turning it anticlockwise is turning it by less than nothing.
        graphics.rotate(-radians, image.getWidth() / 2.0, image.getHeight() / 2.0);
        graphics.drawImage(image, 0, 0, null);
        graphics.dispose();
        return turned;
    }

    /** Returns the current image on its own, for a frame of the game to keep. */
    public Texture still() {
        return new Texture(image, width, height);
    }

    /** Returns the shared image used by the panel when drawing. */
    public BufferedImage getImage() {
        return image;
    }

    /**
     * Advances playback by one game tick, switching images when the current duration is reached.
     * An image with duration 5 remains current through four calls and switches on the fifth.
     * After the final image, playback loops back to the first image.
     */
    public void tick() {
        tickcount++;
        if (tickcount == frames.get(frameIndex).durationTicks()) {
            tickcount = 0;
            frameIndex = (frameIndex + 1) % frames.size();
            image = frames.get(frameIndex).image();
        }
    }

    /** Restarts at the first image with zero elapsed ticks, restoring its entire duration. */
    public void reset() {
        frameIndex = 0;
        tickcount = 0;
        image = frames.getFirst().image();
    }
    
    /** Returns how long the animation takes to play once, in game ticks. */
    public int getDurationTicks() {
        return frames.stream().mapToInt(Frame::durationTicks).sum();
    }

    /** Returns the drawing width in pixels. */
    public int getWidth() {
        return width;
    }
    
    /** Returns the drawing height in pixels. */
    public int getHeight() {
        return height;
    }
}
