package game.interactor.gameModel.entityStates;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.Texture;

import java.util.EnumMap;
import java.util.Map;

/** Loads an entity's animations and plays one of them at a time. */
final class AnimationPlayer {

    /** How long an animation counts as lasting before its images are loaded. */
    static final int DEFAULT_DURATION_TICKS = 15;

    private final Map<Animation, Texture> textures = new EnumMap<>(Animation.class);

    private Texture current;

    /**
     * Loads every animation from its own folder inside the entity's folder.
     *
     * @param loader loads the images
     * @param texturePath the entity's texture folder
     * @param width the drawing width in pixels
     * @param height the drawing height in pixels
     * @param shown the animation to start with
     */
    void load(LoadTextureBoundary loader, String texturePath, int width, int height,
              Animation shown) {
        for (Animation animation : Animation.values()) {
            String path = texturePath + "/" + animation.getDirectory();
            textures.put(animation, loader.loadTexture(path, width, height));
        }
        current = textures.get(shown);
    }

    /**
     * Plays an animation for one tick: from its start if it was not
     * already playing. Does nothing before the images are loaded.
     */
    void play(Animation animation) {
        Texture next = textures.get(animation);
        if (next == null) {
            return;
        }
        if (next != current) {
            current = next;
            current.reset();
        } else {
            current.tick();
        }
    }

    /** Returns how long an animation takes to play once, in ticks. */
    int getDurationTicks(Animation animation) {
        Texture texture = textures.get(animation);
        return texture == null ? DEFAULT_DURATION_TICKS : texture.getDurationTicks();
    }

    /**
     * Returns the animation being played.
     *
     * @throws IllegalStateException if the images have not been loaded
     */
    Texture getTexture() {
        if (current == null) {
            throw new IllegalStateException("Textures are not loaded");
        }
        return current;
    }
}
