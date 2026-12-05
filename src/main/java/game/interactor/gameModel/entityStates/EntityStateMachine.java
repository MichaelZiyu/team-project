package game.interactor.gameModel.entityStates;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.Texture;
import game.interactor.gameModel.systems.systemBoundaries.Collidable;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.Serializable;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Decides what an entity does and shows. This is the only class of
 * this package the rest of the game controls; it joins together:
 * <ul>
 *   <li>{@link MovementRequests}: where the entity is asked to go;</li>
 *   <li>{@link EntityState}: what it is doing, such as attacking;</li>
 *   <li>{@link StatusState}: what affects it meanwhile, such as being stunned;</li>
 *   <li>{@link AnimationPlayer}: the animation that shows it.</li>
 * </ul>
 *
 * A saved game keeps only the status effects: a loaded entity stands
 * still, and needs its texture loader and textures again.
 */
public class EntityStateMachine implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Everything the entity is under, the newest last. */
    private final Set<StatusState> statusStateSet = new LinkedHashSet<>();

    private transient MovementRequests movement;
    private transient EntityState freeState;
    private transient EntityState state;
    private transient AnimationPlayer animations;
    private transient LoadTextureBoundary textureLoader;

    /** Whether the entity is in the air, such as jumping. */
    private transient boolean airborne;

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
     * Shows the entity with the animations in its texture directory.
     * All entities must follow the same animation directory convention.
     * Each animation is loaded from its own subdirectory when first needed.
     *
     * @param texturePath the root texture directory of the entity
     * @param width the drawing width in pixels
     * @param height the drawing height in pixels
     */
    public void loadTexture(String texturePath, int width, int height) {
        animations.load(textureLoader, texturePath, width, height, getAnimationName());
    }

    /**
     * Advances the active state, its animation and all status effects.
     *
     * States remain usable before textures are loaded,
     * allowing simulation without rendering resources.
     */
    public void tick() {
        state = state.tick();
        if (state == freeState) {
            movement.turn(); // It may have faced an enemy instead.
        }
        animations.play(getAnimationName());

        statusStateSet.forEach(StatusState::tick);
        statusStateSet.removeIf(StatusState::isOver);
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
        if (state == freeState) {
            // An entity held in place does not walk on the spot.
            if (isHeldInPlace()) {
                return Animation.REST;
            }
            String jumping = Animation.jumping(getFacing());
            if (airborne && animations.canPlay(jumping)) {
                return jumping;
            }
        }
        return state.getAnimation();
    }

    /**
     * Tells the entity whether it is in the air, to show its animation of jumping, if it has one,
     * while it is free to.
     *
     * @param airborne whether it is in the air
     */
    public void setAirborne(boolean airborne) {
        this.airborne = airborne;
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
        if (Animation.isAction(name)) {
            if (animations.canPlay(name)) {
                // It ends when the other computer says so, not after a set time.
                state = new PoseState(() -> name, true);
            }
            return;
        }
        for (Direction direction : Direction.values()) {
            if (Animation.moving(direction).equals(name)) {
                movement.start(direction);
            }
        }
    }

    /**
     * Starts attacking the way the entity faces, until the attack's
     * animation has played once. Does nothing if the entity cannot act.
     *
     * @param item the name of the item it attacks with, which the animation is named after
     * @return whether the attack started
     */
    public boolean startAttack(String item) {
        if (!canAct()) {
            return false;
        }
        attack(item);
        return true;
    }

    private void attack(String item) {
        perform(Animation.attacking(getFacing(), item));
    }

    /**
     * Plays an animation of the entity's own once, whatever it was doing. It can do nothing else
     * meanwhile.
     *
     * @param animation the animation's folder name, such as "explode"
     */
    public void perform(String animation) {
        state = new AttackState(animation, animations.getDurationTicks(animation), freeState);
    }

    /**
     * Starts charging an item, standing still until the charge is released or cancelled. Does
     * nothing if the entity cannot act.
     *
     * @param item the item's name
     * @param chargeTicks how many ticks it takes to charge
     * @param lock finds an enemy to aim at
     * @param onCharged run once it is charged
     * @return whether the entity started charging
     */
    public boolean startCharging(
            String item, int chargeTicks, TargetLock lock, Runnable onCharged) {
        if (!canAct()) {
            return false;
        }
        state = new ChargeState(movement, lock, item, chargeTicks, onCharged);
        return true;
    }

    /**
     * Returns the way a charging entity aims: at its target, or one of eight ways.
     *
     * @return how much is to the right and how much up, for a length of 1; null if not charging
     */
    public double[] getAim() {
        return state instanceof ChargeState charge ? charge.getAim() : null;
    }

    /** Returns the enemy a charging entity aims at, or null if there is none. */
    public Collidable getTarget() {
        return state instanceof ChargeState charge ? charge.getTarget() : null;
    }

    /** Returns whether the entity holds an item that is charged by now. */
    public boolean isCharged() {
        return state instanceof ChargeState charge && charge.isCharged();
    }

    /**
     * Attacks with the item being charged, or just stops charging if it is too early.
     *
     * @return whether the attack started
     */
    public boolean releaseCharge() {
        if (state instanceof ChargeState charge && charge.isCharged()) {
            attack(charge.getItem());
            return true;
        }
        cancelCharge();
        return false;
    }

    /** Stops charging without attacking. */
    public void cancelCharge() {
        if (state instanceof ChargeState) {
            state = freeState;
        }
    }

    /**
     * Holds a pose, whichever way the entity faces, until it ends it or attacks. The pose does not
     * keep it from walking. Does nothing if the entity cannot act.
     *
     * @param pose what its four animations' folder names start with, such as "shield"
     * @return whether the entity holds the pose
     */
    public boolean startPose(String pose) {
        if (!canAct()) {
            return false;
        }
        state = new PoseState(() -> Animation.posing(pose, getFacing()), false);
        return true;
    }

    /** Stops holding a pose. Other actions go on. */
    public void endPose() {
        if (!state.isBusy()) {
            state = freeState;
        }
    }

    /** Puts the entity under a status, in place of any of the same kind. */
    public void addStatus(StatusState status) {
        statusStateSet.removeIf(old -> old.getClass() == status.getClass());
        statusStateSet.add(status);
        if (status.preventsActing()) {
            state = freeState;
        }
    }

    public void removeStatus(StatusState status) {
        statusStateSet.remove(status);
    }

    public List<StatusState> getStatuses() {
        return List.copyOf(statusStateSet);
    }

    /** Ends every status, action and movement: the entity stands still, free to act. */
    public void reset() {
        statusStateSet.clear();
        resetMovement();
        state = freeState;
    }

    /** Returns whether the entity turns attacks back on whoever makes them. */
    public boolean isParrying() {
        return statusStateSet.stream().anyMatch(StatusState::parries);
    }

    /** Returns whether attacks do nothing to the entity. */
    public boolean isInvincible() {
        return statusStateSet.stream().anyMatch(StatusState::preventsHarm);
    }

    /** Returns how much of the damage done to the entity gets through, from 0 to 1. */
    public double getDamageShare() {
        return statusStateSet.stream()
                .mapToDouble(StatusState::getDamageShare)
                .reduce(1, (a, b) -> a * b);
    }

    /** Returns whether the entity can neither walk nor jump. */
    public boolean isHeldInPlace() {
        return state instanceof ChargeState
                || statusStateSet.stream().anyMatch(StatusState::preventsMoving);
    }

    /** Returns whether the entity is free to attack, use an item or use a skill. */
    public boolean canAct() {
        return !isBusy() && statusStateSet.stream().noneMatch(StatusState::preventsActing);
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
        return isBusy() || isHeldInPlace() ? 0 : movement.getHorizontalDirection();
    }

    /**
     * Returns the effective vertical movement direction.
     */
    public int getVerticalDirection() {
        return isBusy() || isHeldInPlace() ? 0 : movement.getVerticalDirection();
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
