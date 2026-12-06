package game.interactor.gameModel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

import game.interactor.gameModel.core.Texture;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link Texture}.
 *
 * <p>Verifies animation playback, frame duration, animation looping,
 * reset behavior, static textures, and validation of animation data.</p>
 */
class TextureTest {

    /**
     * Creates a placeholder image for testing texture behavior
     * without depending on external image resources.
     *
     * @return a new 2-by-2 ARGB image
     */
    private static BufferedImage image() {
        return new BufferedImage(2, 2, BufferedImage.TYPE_INT_ARGB);
    }

    /**
     * Verifies that each image remains active for its specified number
     * of ticks and that the animation loops back to the first image
     * after the last image completes its duration.
     *
     * Also verifies that the specified texture dimensions are preserved.
     */
    @Test
    void switchesAfterEachDurationAndLoops() {
        BufferedImage first = image();
        BufferedImage second = image();

        Texture texture = new Texture(List.of(
                new Texture.Frame(first, 5),
                new Texture.Frame(second, 2)), 40, 60);

        // The animation starts with the first image.
        assertSame(first, texture.getImage());

        // The first image remains active for the first four ticks.
        for (int i = 0; i < 4; i++) {
            texture.tick();
            assertSame(first, texture.getImage());
        }

        // The fifth tick advances the animation to the second image.
        texture.tick();
        assertSame(second, texture.getImage());

        // The second image remains active until its duration is reached.
        texture.tick();
        assertSame(second, texture.getImage());

        // The animation loops back to the first image.
        texture.tick();
        assertSame(first, texture.getImage());

        // Verify that the logical texture dimensions are preserved.
        assertEquals(40, texture.getWidth());
        assertEquals(60, texture.getHeight());
    }

    /**
     * Verifies that resetting an animation restores both the first image
     * and its initial playback state.
     *
     * The first image must remain active for its full specified duration
     * after the reset, regardless of the previous animation state.
     */
    @Test
    void resetRestoresFirstImageAndItsFullDuration() {
        BufferedImage first = image();
        BufferedImage second = image();

        Texture texture = new Texture(List.of(
                new Texture.Frame(first, 2),
                new Texture.Frame(second, 5)), 2, 2);

        // Advance the animation to the middle of the second frame.
        texture.tick();
        texture.tick();
        texture.tick();
        assertSame(second, texture.getImage());

        // Reset the animation to its initial state.
        texture.reset();
        assertSame(first, texture.getImage());

        // Verify that the first frame receives its full duration.
        texture.tick();
        assertSame(first, texture.getImage());

        texture.tick();
        assertSame(second, texture.getImage());
    }

    /**
     * Verifies that a texture constructed from a single image behaves
     * as a static texture.
     *
     * Neither advancing nor resetting the texture should change
     * the displayed image.
     */
    @Test
    void singleImageConstructorRemainsStatic() {
        BufferedImage image = image();
        Texture texture = new Texture(image, 20, 30);

        // Repeated ticks must not change the displayed image.
        for (int i = 0; i < 10; i++) {
            texture.tick();
            assertSame(image, texture.getImage());
        }

        // Resetting a static texture must not change its image.
        texture.reset();
        assertSame(image, texture.getImage());
    }

    /**
     * Verifies that Texture maintains a defensive copy of the supplied
     * frame list and rejects invalid animation data.
     *
     * Invalid animation data includes empty frame lists, non-positive
     * frame durations, and null frame images.
     */
    @Test
    void copiesFrameListAndRejectsInvalidAnimationData() {
        BufferedImage image = image();

        List<Texture.Frame> frames = new ArrayList<>(
                List.of(new Texture.Frame(image, 1)));

        Texture texture = new Texture(frames, 2, 2);

        // Modifying the original list must not affect the texture.
        frames.clear();
        texture.tick();
        assertSame(image, texture.getImage());

        // An animation must contain at least one frame.
        assertThrows(IllegalArgumentException.class,
                () -> new Texture(List.of(), 2, 2));

        // Each frame must have a strictly positive duration.
        assertThrows(IllegalArgumentException.class,
                () -> new Texture.Frame(image, 0));

        assertThrows(IllegalArgumentException.class,
                () -> new Texture.Frame(image, -1));

        // Each frame must contain a non-null image.
        assertThrows(NullPointerException.class,
                () -> new Texture.Frame(null, 1));
    }
}