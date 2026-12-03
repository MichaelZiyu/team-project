package game.interactor.gameModel.entityStates;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.Texture;

import java.io.Serializable;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Manages an entity's movement, status effects, and animation.
 *
 * Horizontal and vertical movement are tracked independently.
 * During diagonal movement, the most recently requested movement
 * axis determines the active animation.
 *
 * Textures and resource-loading dependencies are runtime resources
 * and must be restored after deserialization.
 */
public class EntityStateMachine implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * Movement animations and their corresponding resource directories.
     */
    public enum Animation {

        REST("rest"),
        FORWARD("moveforward"),
        BACKWARD("movebackward"),
        LEFT("moveleft"),
        RIGHT("moveright");

        private final String directory;

        Animation(String directory) {
            this.directory = directory;
        }

        public String getDirectory() {
            return directory;
        }
    }

    private final HorizontalMovementState horizontalState =
            new HorizontalMovementState();

    private final VerticalMovementState verticalState =
            new VerticalMovementState();

    private final Set<StatusState> statusStateSet = new HashSet<>();

    /**
     * Whether horizontal movement has animation priority over
     * vertical movement.
     */
    private boolean horizontalPriority = false;

    /**
     * Whether running has been requested.
     */
    private boolean running = false;

    /**
     * Runtime dependency used to load animation resources.
     */
    private transient LoadTextureBoundary textureLoader;

    /**
     * All movement animations available to this entity.
     */
    private transient Map<Animation, Texture> textures;

    /**
     * The movement animation currently being played.
     */
    private transient Texture currentTexture;

    public EntityStateMachine(LoadTextureBoundary textureLoader) {
        this.textureLoader = Objects.requireNonNull(textureLoader);
    }

    /**
     * Restores the texture-loading dependency after deserialization.
     *
     * @param textureLoader the resource-loading implementation
     */
    public void setTextureLoader(LoadTextureBoundary textureLoader) {
        this.textureLoader = Objects.requireNonNull(textureLoader);
    }

    /**
     * Loads movement animations from the entity's texture directory.
     * All entities must follow the same animation directory convention.
     * Each animation is loaded from its corresponding subdirectory.
     *
     * @param texturePath the root texture directory of the entity
     * @param width the drawing width in pixels
     * @param height the drawing height in pixels
     */
    public void loadTexture(String texturePath, int width, int height) {

        Map<Animation, Texture> loadedTextures =
                new EnumMap<>(Animation.class);

        for (Animation animation : Animation.values()) {
            String path = texturePath + "/" + animation.getDirectory();

            loadedTextures.put(
                    animation,
                    textureLoader.loadTexture(path, width, height)
            );
        }

        this.textures = loadedTextures;
        this.currentTexture = textures.get(resolveAnimation());
        this.currentTexture.reset();
    }

    /**
     * Advances the active movement animation and all status effects.
     *
     * Movement states remain usable before textures are loaded,
     * allowing simulation without rendering resources.
     */
    public void tick() {
        if (textures != null) {
            updateTexture();
        }

        for (StatusState state : statusStateSet) {
            state.tick();
        }
    }

    /**
     * Selects the animation corresponding to the current movement.
     *
     * During diagonal movement, the most recently requested axis
     * takes priority. If that axis is resting, the other axis
     * determines the animation.
     */
    private Animation resolveAnimation() {
        int horizontal = horizontalState.getDirection();
        int vertical = verticalState.getDirection();

        if (horizontal != 0 && (horizontalPriority || vertical == 0)) {
            return horizontal < 0 ? Animation.LEFT : Animation.RIGHT;
        }

        if (vertical != 0) {
            return vertical < 0 ? Animation.FORWARD : Animation.BACKWARD;
        }

        return Animation.REST;
    }

    /**
     * Switches animations when necessary and otherwise advances
     * the current animation by one tick.
     */
    private void updateTexture() {
        Texture nextTexture = textures.get(resolveAnimation());

        if (currentTexture != nextTexture) {
            currentTexture = nextTexture;
            currentTexture.reset();
        } else {
            currentTexture.tick();
        }
    }

    /**
     * Returns the active movement texture.
     *
     * @throws IllegalStateException if textures have not been loaded
     */
    public Texture getTexture() {
        if (currentTexture == null) {
            throw new IllegalStateException("Textures are not loaded");
        }

        return currentTexture;
    }

    /**
     * Returns the name of the animation the entity shows now: its
     * folder name, such as "moveleft" or "rest".
     *
     * @return the animation's name
     */
    public String getAnimationName() {
        return resolveAnimation().getDirectory();
    }

    /**
     * Shows an animation by name, as another player's computer reported
     * it: moving that way, or standing still. An unknown name means
     * standing still.
     *
     * @param state the animation's folder name, such as "moveleft"
     */
    public void setState(String state) {
        resetMovement();
        for (Animation animation : Animation.values()) {
            if (animation.getDirectory().equals(state)) {
                switch (animation) {
                    case FORWARD -> startMovingForward();
                    case BACKWARD -> startMovingBackward();
                    case LEFT -> startMovingLeft();
                    case RIGHT -> startMovingRight();
                    default -> {
                        // REST: standing still, as reset.
                    }
                }
            }
        }
    }

    /**
     * Returns the effective horizontal movement direction.
     */
    public int getHorizontalDirection() {
        return horizontalState.getDirection();
    }

    /**
     * Returns the effective vertical movement direction.
     */
    public int getVerticalDirection() {
        return verticalState.getDirection();
    }

    /**
     * Checks whether the entity has no requested movement.
     */
    public boolean isResting() {
        return horizontalState.isResting()
                && verticalState.isResting();
    }

    /**
     * Returns whether running is currently requested.
     */
    public boolean isRunning() {
        return running;
    }

    public void startMovingForward() {
        verticalState.startMovingForward();
        horizontalPriority = false;
    }

    public void stopMovingForward() {
        verticalState.stopMovingForward();
    }

    public void startMovingBackward() {
        verticalState.startMovingBackward();
        horizontalPriority = false;
    }

    public void stopMovingBackward() {
        verticalState.stopMovingBackward();
    }

    public void startMovingLeft() {
        horizontalState.startMovingLeft();
        horizontalPriority = true;
    }

    public void stopMovingLeft() {
        horizontalState.stopMovingLeft();
    }

    public void startMovingRight() {
        horizontalState.startMovingRight();
        horizontalPriority = true;
    }

    public void stopMovingRight() {
        horizontalState.stopMovingRight();
    }

    public void startRunning() {
        running = true;
    }

    public void stopRunning() {
        running = false;
    }

    /**
     * Clears all movement requests and resets animation priority.
     */
    public void resetMovement() {
        horizontalState.reset();
        verticalState.reset();
        horizontalPriority = false;
        running = false;
    }
}