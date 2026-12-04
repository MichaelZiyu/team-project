package game.interactor.gameModel.entityStates;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.Texture;

import java.util.HashMap;
import java.util.Map;

/** Plays one of an entity's animations at a time, loading each when it is first needed. */
final class AnimationPlayer {

    /** How long an animation counts as lasting before its images can be loaded. */
    static final int DEFAULT_DURATION_TICKS = 15;

    /** How many times wider and higher than the entity the images of its actions are. */
    private static final int ACTION_WIDTHS = 3;
    private static final int ACTION_HEIGHTS = 2;

    private final Map<String, Texture> textures = new HashMap<>();

    /** Null until the entity's textures are asked for. */
    private LoadTextureBoundary loader;
    private String texturePath;
    private int width;
    private int height;

    private Texture current;

    /**
     * Starts showing the entity.
     *
     * @param loader loads the images
     * @param texturePath the entity's texture folder, with a folder for each animation
     * @param width the entity's drawing width in pixels
     * @param height the entity's drawing height in pixels
     * @param shown the animation to start with
     */
    void load(LoadTextureBoundary loader, String texturePath, int width, int height,
              String shown) {
        this.loader = loader;
        this.texturePath = texturePath;
        this.width = width;
        this.height = height;
        textures.clear();
        current = find(shown);
    }

    private Texture find(String animation) {
        return textures.computeIfAbsent(animation, name -> {
            boolean action = Animation.isAction(name);
            return loader.loadTexture(
                    texturePath + "/" + name,
                    action ? width * ACTION_WIDTHS : width,
                    action ? height * ACTION_HEIGHTS : height);
        });
    }

    /** Returns whether the entity has an animation, as far as is known before loading any. */
    boolean canPlay(String animation) {
        try {
            return loader == null || find(animation) != null;
        } catch (IllegalArgumentException noSuchFolder) {
            return false;
        }
    }

    /**
     * Plays an animation for one tick: from its start if it was not
     * already playing. Does nothing before {@link #load}.
     */
    void play(String animation) {
        if (loader == null) {
            return;
        }
        Texture next = find(animation);
        if (next != current) {
            current = next;
            current.reset();
        } else {
            current.tick();
        }
    }

    /** Returns how long an animation takes to play once, in ticks. */
    int getDurationTicks(String animation) {
        return loader == null ? DEFAULT_DURATION_TICKS : find(animation).getDurationTicks();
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
