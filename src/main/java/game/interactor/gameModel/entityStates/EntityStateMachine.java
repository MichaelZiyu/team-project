package game.interactor.gameModel.entityStates;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.Texture;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.ObjectStreamField;
import java.io.Serializable;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Manages an entity's movement, status effects, and animation.
 *
 * The current behavior handles input, supplies movement and animation,
 * and decides which behavior follows each request or tick.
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
        RIGHT("moveright"),
        ATTACK("attack");

        private final String directory;

        Animation(String directory) {
            this.directory = directory;
        }

        public String getDirectory() {
            return directory;
        }
    }

    // Preserve the existing save format while moving input ownership into the behavior context.
    private static final ObjectStreamField[] serialPersistentFields = {
            new ObjectStreamField("horizontalState", HorizontalMovementState.class),
            new ObjectStreamField("verticalState", VerticalMovementState.class),
            new ObjectStreamField("horizontalPriority", boolean.class),
            new ObjectStreamField("running", boolean.class),
            new ObjectStreamField("statusStateSet", Set.class),
            new ObjectStreamField("currentMotionState", MotionBehavior.class)
    };

    private transient MovementContext movement = new MovementContext();
    private transient Set<StatusState> statusStateSet = new HashSet<>();
    private transient MotionBehavior currentMotionState = MotionState.REST;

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
    private transient String texturePath;
    private transient int textureWidth;
    private transient int textureHeight;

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

        // Additional behaviors load their resources only when selected.
        Set<Animation> initialAnimations = EnumSet.range(Animation.REST, Animation.RIGHT);
        Animation activeAnimation = currentMotionState.getAnimation(movement);
        initialAnimations.add(activeAnimation);
        for (Animation animation : initialAnimations) {
            String path = texturePath + "/" + animation.getDirectory();

            loadedTextures.put(
                    animation,
                    textureLoader.loadTexture(path, width, height)
            );
        }

        Texture activeTexture = loadedTextures.get(activeAnimation);
        activeTexture.reset();
        this.texturePath = texturePath;
        this.textureWidth = width;
        this.textureHeight = height;
        this.textures = loadedTextures;
        this.currentTexture = activeTexture;
    }

    /**
     * Advances the active movement animation and all status effects.
     *
     * Movement states remain usable before textures are loaded,
     * allowing simulation without rendering resources.
     */
    public void tick() {
        setMotionState(currentMotionState.tick(movement));
        if (textures != null) {
            updateTexture();
        }

        for (StatusState state : statusStateSet) {
            state.tick();
        }
    }

    private void handleMovement(MovementCommand command) {
        setMotionState(currentMotionState.handle(command, movement));
    }

    /**
     * Switches animations when necessary and otherwise advances
     * the current animation by one tick.
     */
    private void updateTexture() {
        Texture nextTexture = textureFor(currentMotionState);

        if (currentTexture != nextTexture) {
            currentTexture = nextTexture;
            currentTexture.reset();
        } else {
            currentTexture.tick();
        }
    }

    private Texture textureFor(MotionBehavior state) {
        return textures.computeIfAbsent(state.getAnimation(movement),
                animation -> textureLoader.loadTexture(
                        texturePath + "/" + animation.getDirectory(), textureWidth, textureHeight));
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
     * Returns the effective horizontal movement direction.
     */
    public int getHorizontalDirection() {
        if (currentMotionState instanceof LocomotionBehavior locomotion) {
            return locomotion.getHorizontalDirection(movement);
        }
        return 0;
    }

    /**
     * Returns the effective vertical movement direction.
     */
    public int getVerticalDirection() {
        if (currentMotionState instanceof LocomotionBehavior locomotion) {
            return locomotion.getVerticalDirection(movement);
        }
        return 0;
    }

    /**
     * Returns whether the active behavior is resting.
     */
    public boolean isResting() {
        return currentMotionState.isResting();
    }

    /** Returns the current behavior, including before textures are loaded or tick is called. */
    public MotionBehavior getCurrentMotionState() {
        return currentMotionState;
    }

    /** Installs a behavior whose input and tick handlers control subsequent transitions. */
    public void setMotionState(MotionBehavior state) {
        currentMotionState = Objects.requireNonNull(state);
    }

    /**
     * Returns the active behavior's running flag. Locomotion retains the run request at rest.
     */
    public boolean isRunning() {
        return currentMotionState instanceof LocomotionBehavior locomotion
                && locomotion.isRunning(movement);
    }

    /** Requests an attack and reports whether the active behavior accepted it. */
    public boolean attack() {
        MotionBehavior nextState = currentMotionState.attack(movement);
        if (nextState == currentMotionState) {
            return false;
        }
        if (textures != null) {
            Texture attackTexture = textureFor(nextState);
            attackTexture.reset();
            currentTexture = attackTexture;
        }
        setMotionState(nextState);
        return true;
    }

    public boolean isAttacking() {
        return currentMotionState instanceof AttackState;
    }

    public void startMovingForward() {
        handleMovement(MovementCommand.START_FORWARD);
    }

    public void stopMovingForward() {
        handleMovement(MovementCommand.STOP_FORWARD);
    }

    public void startMovingBackward() {
        handleMovement(MovementCommand.START_BACKWARD);
    }

    public void stopMovingBackward() {
        handleMovement(MovementCommand.STOP_BACKWARD);
    }

    public void startMovingLeft() {
        handleMovement(MovementCommand.START_LEFT);
    }

    public void stopMovingLeft() {
        handleMovement(MovementCommand.STOP_LEFT);
    }

    public void startMovingRight() {
        handleMovement(MovementCommand.START_RIGHT);
    }

    public void stopMovingRight() {
        handleMovement(MovementCommand.STOP_RIGHT);
    }

    public void startRunning() {
        handleMovement(MovementCommand.START_RUNNING);
    }

    public void stopRunning() {
        handleMovement(MovementCommand.STOP_RUNNING);
    }

    /**
     * Asks the active behavior to clear movement requests.
     */
    public void resetMovement() {
        handleMovement(MovementCommand.RESET);
    }

    public void addStatusState(StatusState state) {
        statusStateSet.add(Objects.requireNonNull(state));
    }

    public void removeStatusState(StatusState state) {
        statusStateSet.remove(state);
    }

    public boolean hasStatusState(StatusState state) {
        return statusStateSet.contains(state);
    }

    private void writeObject(ObjectOutputStream output) throws IOException {
        ObjectOutputStream.PutField fields = output.putFields();
        fields.put("horizontalState", movement.horizontalState);
        fields.put("verticalState", movement.verticalState);
        fields.put("horizontalPriority", movement.horizontalPriority);
        fields.put("running", movement.running);
        fields.put("statusStateSet", statusStateSet);
        fields.put("currentMotionState", currentMotionState);
        output.writeFields();
    }

    /** Old saves infer locomotion once; new saves retain their actual behavior. */
    @SuppressWarnings("unchecked")
    private void readObject(ObjectInputStream input) throws IOException, ClassNotFoundException {
        ObjectInputStream.GetField fields = input.readFields();
        movement = new MovementContext(
                (HorizontalMovementState) fields.get("horizontalState", null),
                (VerticalMovementState) fields.get("verticalState", null),
                fields.get("horizontalPriority", false),
                fields.get("running", false));
        statusStateSet = (Set<StatusState>) fields.get("statusStateSet", null);
        currentMotionState = (MotionBehavior) fields.get("currentMotionState", null);
        if (currentMotionState == null) {
            currentMotionState = MotionState.fromMovement(movement);
        }
    }
}
