package game.interactor.gameModel.entityStates;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.Texture;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.Serializable;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Decides what an entity does and shows. This is the only class of
 * this package the rest of the game controls; it joins together:
 * <ul>
 *   <li>{@link MovementRequests}: where the entity is asked to go;</li>
 *   <li>{@link EntityState}: what it is doing, such as attacking;</li>
 *   <li>{@link AnimationPlayer}: the animation that shows it.</li>
 * </ul>
 *
 * A saved game keeps only the status effects: a loaded entity stands
 * still, and needs its texture loader and textures again.
 */
public class EntityStateMachine implements Serializable {

    private static final long serialVersionUID = 1L;

    private final Set<StatusState> statusStateSet = new HashSet<>();

    private transient MovementRequests movement;
    private transient EntityState freeState;
    private transient EntityState state;
    private transient AnimationPlayer animations;
    private transient LoadTextureBoundary textureLoader;

    public EntityStateMachine(LoadTextureBoundary textureLoader) {
        this.textureLoader = Objects.requireNonNull(textureLoader);
        standStill();
    }

    private void readObject(ObjectInputStream input) throws IOException, ClassNotFoundException {
        input.defaultReadObject();
        standStill();
    }

    /** Sets up everything that is not saved. */
    private void standStill() {
        movement = new MovementRequests();
        freeState = new FreeState(movement);
        state = freeState;
        animations = new AnimationPlayer();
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
     * Loads all animations from the entity's texture directory.
     * All entities must follow the same animation directory convention.
     * Each animation is loaded from its corresponding subdirectory.
     *
     * @param texturePath the root texture directory of the entity
     * @param width the drawing width in pixels
     * @param height the drawing height in pixels
     */
    public void loadTexture(String texturePath, int width, int height) {
        animations.load(textureLoader, texturePath, width, height, state.getAnimation());
    }

    /**
     * Advances the active state, its animation and all status effects.
     *
     * States remain usable before textures are loaded,
     * allowing simulation without rendering resources.
     */
    public void tick() {
        state = state.tick();
        animations.play(state.getAnimation());

        for (StatusState status : statusStateSet) {
            status.tick();
        }
    }

    /**
     * Returns the active animation's texture.
     *
     * @throws IllegalStateException if textures have not been loaded
     */
    public Texture getTexture() {
        return animations.getTexture();
    }

    /**
     * Returns the name of the animation the entity shows now: its
     * folder name, such as "moveleft" or "rest".
     *
     * @return the animation's name
     */
    public String getAnimationName() {
        return state.getAnimation().getDirectory();
    }

    /**
     * Shows an animation by name, as another player's computer reported
     * it, until told otherwise. An unknown name means standing still.
     *
     * @param name the animation's folder name, such as "moveleft"
     */
    public void setState(String name) {
        resetMovement();
        state = freeState;
        for (Animation animation : Animation.values()) {
            if (animation.getDirectory().equals(name)) {
                switch (animation) {
                    case REST -> { }
                    case MOVE_UP -> startMovingForward();
                    case MOVE_DOWN -> startMovingBackward();
                    case MOVE_LEFT -> startMovingLeft();
                    case MOVE_RIGHT -> startMovingRight();
                    case ATTACK_UP -> showAttack(Direction.UP);
                    case ATTACK_DOWN -> showAttack(Direction.DOWN);
                    case ATTACK_LEFT -> showAttack(Direction.LEFT);
                    case ATTACK_RIGHT -> showAttack(Direction.RIGHT);
                }
            }
        }
    }

    /** Shows an attack that ends when the other computer says so, not after a set time. */
    private void showAttack(Direction direction) {
        state = new AttackState(direction, Integer.MAX_VALUE, freeState);
    }

    /**
     * Starts attacking the way the entity faces, until the attack's
     * animation has played once. Does nothing if the entity is busy.
     *
     * @return whether the attack started
     */
    public boolean startAttack() {
        if (state.isBusy()) {
            return false;
        }
        Direction direction = getFacing();
        int duration = animations.getDurationTicks(Animation.attacking(direction));
        state = new AttackState(direction, duration, freeState);
        return true;
    }

    /**
     * Returns whether the entity is in the middle of an action, such as
     * an attack, that keeps it from walking and from other actions.
     */
    public boolean isBusy() {
        return state.isBusy();
    }

    /** Returns the way the entity faces: the way it goes, or went last. */
    public Direction getFacing() {
        return movement.getFacing();
    }

    /**
     * Returns the effective horizontal movement direction.
     */
    public int getHorizontalDirection() {
        return isBusy() ? 0 : movement.getHorizontalDirection();
    }

    /**
     * Returns the effective vertical movement direction.
     */
    public int getVerticalDirection() {
        return isBusy() ? 0 : movement.getVerticalDirection();
    }

    /**
     * Checks whether the entity has no requested movement.
     */
    public boolean isResting() {
        return movement.isResting();
    }

    /**
     * Returns whether running is currently requested.
     */
    public boolean isRunning() {
        return movement.isRunning();
    }

    public void startMovingForward() {
        movement.start(Direction.UP);
    }

    public void stopMovingForward() {
        movement.stop(Direction.UP);
    }

    public void startMovingBackward() {
        movement.start(Direction.DOWN);
    }

    public void stopMovingBackward() {
        movement.stop(Direction.DOWN);
    }

    public void startMovingLeft() {
        movement.start(Direction.LEFT);
    }

    public void stopMovingLeft() {
        movement.stop(Direction.LEFT);
    }

    public void startMovingRight() {
        movement.start(Direction.RIGHT);
    }

    public void stopMovingRight() {
        movement.stop(Direction.RIGHT);
    }

    public void startRunning() {
        movement.setRunning(true);
    }

    public void stopRunning() {
        movement.setRunning(false);
    }

    /**
     * Clears all movement requests and resets animation priority.
     */
    public void resetMovement() {
        movement.reset();
    }
}
