package game.interactor.gameModel.entityStates;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.core.Texture;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Plays one of an entity's animations at a time, loading each when it is first needed. An entity's
 * animations may be spread over several folders, such as those of its own and those of a skin it
 * wears: each is taken from the first folder that has it.
 */
final class AnimationPlayer {

    /** How long an animation counts as lasting before its images can be loaded. */
    static final int DEFAULT_DURATION_TICKS = 15;

    /** How many times wider and higher than the entity the images of its actions are. */
    private static final int ACTION_WIDTHS = 3;
    private static final int ACTION_HEIGHTS = 2;

    private final Map<String, Texture> textures = new HashMap<>();

    /** The animations found missing, so that they are not looked for again. */
    private final Set<String> missing = new HashSet<>();

    /** Null until the entity's textures are asked for. */
    private LoadTextureBoundary loader;
    private List<String> folders;
    private int width;
    private int height;

    private Texture current;

    /**
     * Starts showing the entity.
     *
     * @param loader loads the images
     * @param folders the entity's texture folders, each with a folder for some of its
     *     animations, the first to look in first
     * @param width the entity's drawing width in pixels
     * @param height the entity's drawing height in pixels
     * @param shown the animation to start with
     */
    void load(LoadTextureBoundary loader, List<String> folders, int width, int height,
              String shown) {
        if (folders.isEmpty()) {
            throw new IllegalArgumentException("An entity needs a texture folder");
        }
        this.loader = loader;
        this.folders = List.copyOf(folders);
        this.width = width;
        this.height = height;
        textures.clear();
        missing.clear();
        current = find(shown);
    }

    private Texture find(String animation) {
        return textures.computeIfAbsent(animation, name -> {
            if (!Animation.isAction(name)) {
                return loadFromFirst(name, width, height);
            }
            Texture texture = loadFromFirst(name, width * ACTION_WIDTHS, height * ACTION_HEIGHTS);
            // Images larger than that, for an action that needs more room, such as a skin's
            // level-up, are drawn pixel for pixel, the entity's feet still at the bottom middle.
            int imageWidth = texture.getImage().getWidth();
            int imageHeight = texture.getImage().getHeight();
            if (imageWidth <= texture.getWidth() && imageHeight <= texture.getHeight()) {
                return texture;
            }
            return new Texture(texture, Math.max(imageWidth, texture.getWidth()),
                    Math.max(imageHeight, texture.getHeight()));
        });
    }

    /**
     * Loads an animation from the first of the entity's folders that has it.
     *
     * @throws IllegalArgumentException if none has it
     */
    private Texture loadFromFirst(String animation, int drawnWidth, int drawnHeight) {
        IllegalArgumentException missingEverywhere = null;
        for (String folder : folders) {
            try {
                return loader.loadTexture(folder + "/" + animation, drawnWidth, drawnHeight);
            } catch (IllegalArgumentException notHere) {
                missingEverywhere = notHere;
            }
        }
        throw missingEverywhere;
    }

    /** Returns whether the entity has an animation. It has none before {@link #load}. */
    boolean canPlay(String animation) {
        if (loader == null || missing.contains(animation)) {
            return false;
        }
        try {
            return find(animation) != null;
        } catch (IllegalArgumentException noSuchFolder) {
            missing.add(animation);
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
