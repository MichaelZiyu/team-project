package game.interactor.gamemodel.entitystates;

import game.data.LoadTextureBoundary;
import game.interactor.gamemodel.Texture;
import game.interactor.gamemodel.systems.systemboundaries.Collidable;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.Serializable;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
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
 * <p>A saved game keeps only the status effects: a loaded entity stands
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
  /**
   * How many more ticks each item put away while charging still takes to charge, by its name:
   * charging it again goes on from there. Lost with a saved game, like what the entity does.
   */
  private transient Map<String, Integer> putAwayCharges;

  /** Whether the entity is in the air, such as jumping. */
  private transient boolean airborne;

  /** How the entity stands and walks, such as burrowed; null for the usual way. */
  private transient String stance;

  /**
   * Creates the states of an entity standing still.
   *
   * @param textureLoader loads the entity's animations
   */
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
    freeState = new FreeState(movement, () -> stance);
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
    loadTexture(List.of(texturePath), width, height);
  }

  /**
   * Shows the entity with the animations in several texture directories, such as its own and
   * those of a skin it wears. Each animation is taken from the first directory that has it.
   *
   * @param texturePaths the texture directories, the first to look in first
   * @param width the drawing width in pixels
   * @param height the drawing height in pixels
   */
  public void loadTexture(List<String> texturePaths, int width, int height) {
    animations.load(textureLoader, texturePaths, width, height, getAnimationName());
  }

  /**
   * Advances the active state, its animation and all status effects.
   *
   * <p>States remain usable before textures are loaded,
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
    Direction facing = getFacing();
    movement.drive(statusStateSet.stream()
        .map(status -> status.drive(facing))
        .filter(Objects::nonNull)
        .findFirst()
        .orElse(null));
  }

  /**
   * Returns how many times as fast as usual its statuses make the entity move: 1 and the bonus
   * of every status it is under now added up, though never less than standing still. It is
   * worked out afresh from them, so a status that ends takes away its own share and no other.
   */
  public double getStatusSpeedCoefficient() {
    return Math.max(0, 1 + statusStateSet.stream().mapToDouble(StatusState::getSpeedBonus).sum());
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
        return Animation.inStance(Animation.REST, stance);
      }
      String jumping = Animation.jumping(getFacing());
      if (airborne && animations.canPlay(jumping)) {
        return jumping;
      }
    }
    if (state instanceof ChargeState charge) {
      String glowing = charge.getGlowingAnimation();
      if (glowing != null && animations.canPlay(glowing)) {
        return glowing;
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
    stance = Animation.stanceOf(name);
    String plain = Animation.withoutStance(name);
    if (Animation.isAction(plain)) {
      if (animations.canPlay(plain)) {
        // It ends when the other computer says so, not after a set time.
        state = new PoseState(() -> plain, true);
      }
      return;
    }
    for (Direction direction : Direction.values()) {
      if (Animation.moving(direction).equals(plain)) {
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
    if (!canAttack()) {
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
    perform(animation, animations.getDurationTicks(animation));
  }

  /**
   * Plays an animation of the entity's own for a number of ticks, whatever it was doing, over
   * again if it is shorter. It can do nothing else meanwhile.
   *
   * @param animation the animation's folder name, such as "slamleft"
   * @param ticks how many ticks it lasts
   */
  public void perform(String animation, int ticks) {
    state = new AttackState(animation, ticks, freeState);
  }

  /**
   * Names the animation of an action the way the entity faces, such as "slamleft" for "slam".
   *
   * @param action what the four animations' folder names start with
   * @return the one for the way it faces
   */
  public String facing(String action) {
    return Animation.posing(action, getFacing());
  }

  /**
   * Starts charging an item, walking slowly until the charge is released or cancelled. Does
   * nothing if the entity cannot act, unless, hanging in the air, it cuts short an attack.
   *
   * @param item the item's name
   * @param chargeTicks how many ticks it takes to charge
   * @param walkingShare how much of its usual speed the entity walks at meanwhile
   * @param lock finds an enemy to aim at
   * @param hovers whether it hangs where it is in the air meanwhile, unable to walk
   * @param onCharged run once it is charged
   * @return whether the entity started charging
   */
  public boolean startCharging(
      String item, int chargeTicks, double walkingShare, TargetLock lock, boolean hovers,
      Runnable onCharged) {
    if (!canStartUsing(hovers)) {
      return false;
    }
    Integer left = putAwayCharges().remove(item);
    state = new ChargeState(movement, lock, item, chargeTicks,
        left == null ? chargeTicks : Math.min(left, chargeTicks),
        hovers ? 0 : walkingShare, hovers, onCharged);
    return true;
  }

  /**
   * Puts away the item being charged, such as when another is taken in hand, keeping its
   * charge: charged again, it goes on from where it was, and one already charged is charged
   * again at once. Does nothing if nothing is being charged.
   */
  public void keepChargeAside() {
    if (state instanceof ChargeState charge) {
      // At least a tick, so that it is told when it is charged again.
      putAwayCharges().put(charge.getItem(), Math.max(1, charge.getRemainingTicks()));
      state = freeState;
    }
  }

  private Map<String, Integer> putAwayCharges() {
    if (putAwayCharges == null) {
      putAwayCharges = new HashMap<>();
    }
    return putAwayCharges;
  }

  /** Returns whether the entity hangs in the air, charging an item there. */
  public boolean isHovering() {
    return state instanceof ChargeState charge && charge.hovers();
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

  /**
   * Returns how far the item being charged is charged: from 0 as it starts to 1 once it is
   * charged, staying 1 until let go of; 0 if nothing is being charged.
   */
  public double getChargeProgress() {
    return state instanceof ChargeState charge ? charge.getProgress() : 0;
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
    return canAct() && takePose(pose);
  }

  /**
   * Holds a pose at once, as {@link #startPose} does, even in the middle of an attack or of
   * charging an item, which it ends. Does nothing if a status keeps the entity from acting.
   *
   * @param pose what its four animations' folder names start with, such as "shield"
   * @return whether the entity holds the pose
   */
  public boolean takePose(String pose) {
    if (statusStateSet.stream().anyMatch(StatusState::preventsActing)) {
      return false;
    }
    state = new PoseState(() -> Animation.posing(pose, getFacing()), false);
    return true;
  }

  /**
   * Returns whether the entity is seen holding a pose, whichever way it faces.
   *
   * @param pose what its four animations' folder names start with, such as "shield"
   */
  public boolean isPosing(String pose) {
    String shown = getAnimationName();
    for (Direction direction : Direction.values()) {
      if (Animation.posing(pose, direction).equals(shown)) {
        return true;
      }
    }
    return false;
  }

  /** Stops holding a pose. Other actions go on. */
  public void endPose() {
    if (!state.isBusy()) {
      state = freeState;
    }
  }

  /**
   * Puts the entity under a status, in place of any of the same kind. A harmful status does
   * not stay on an entity that is purified; being purified takes every harmful status away.
   */
  public void addStatus(StatusState status) {
    if (status.isHarmful() && isPurified()) {
      return;
    }
    statusStateSet.removeIf(old -> old.getClass() == status.getClass());
    statusStateSet.add(status);
    if (status.purifies()) {
      statusStateSet.removeIf(StatusState::isHarmful);
    }
    if (status.preventsActing()) {
      state = freeState;
    }
  }

  private boolean isPurified() {
    return statusStateSet.stream().anyMatch(StatusState::purifies);
  }

  /** Returns whether the entity is stunned. */
  public boolean isStunned() {
    return statusStateSet.stream().anyMatch(StunState.class::isInstance);
  }

  /** Returns how much hp the entity loses each tick to its statuses, which may be a part of one. */
  /**
   * Returns how much hp the entity loses this tick, to every status it is under: those that
   * spare its life take no more than leaves it one hp.
   *
   * @param hp how much hp it has now
   */
  public double getHpLossPerTick(int hp) {
    double lethal = statusStateSet.stream()
        .filter(status -> !status.sparesLife())
        .mapToDouble(StatusState::getHpLossPerTick).sum();
    double sparing = statusStateSet.stream()
        .filter(StatusState::sparesLife)
        .mapToDouble(StatusState::getHpLossPerTick).sum();
    return lethal + Math.min(sparing, Math.max(0, hp - 1));
  }

  /**
   * Notes how much hp the entity has, once a tick, before the statuses count it down.
   *
   * @param hp how much hp it has now
   */
  public void observeHp(int hp) {
    statusStateSet.forEach(status -> status.observeHp(hp));
    statusStateSet.removeIf(StatusState::isOver);
  }

  /** Returns whether a status keeps the entity from being seen at all. */
  public boolean hidesBody() {
    return statusStateSet.stream().anyMatch(StatusState::hidesBody);
  }

  /**
   * Returns where a status keeps the entity, whatever else moves it, if any does.
   *
   * @return the middle of its feet, in world pixels, or null
   */
  public double[] getAnchor() {
    return statusStateSet.stream()
        .map(StatusState::getAnchor)
        .filter(Objects::nonNull)
        .findFirst()
        .orElse(null);
  }

  /**
   * Sets how the entity stands and walks: its animations of doing so are those of the stance,
   * such as "rest-burrowed" for "burrowed".
   *
   * @param stance the stance, or null for the usual way
   */
  public void setStance(String stance) {
    this.stance = stance;
  }

  /** Returns how the entity stands and walks, or null for the usual way. */
  public String getStance() {
    return stance;
  }

  /**
   * Turns the entity to face the way nearest to a direction, without walking.
   *
   * @param right how far right the direction goes; negative for left
   * @param up how far up it goes; negative for down
   */
  public void face(double right, double up) {
    if (right != 0 || up != 0) {
      movement.face(Direction.nearestTo(right, up));
    }
  }

  /**
   * Takes a status off the entity.
   *
   * @param status the status
   */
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
    putAwayCharges().clear();
  }

  /** Returns whether the entity turns attacks back on whoever makes them. */
  public boolean isParrying() {
    return statusStateSet.stream().anyMatch(StatusState::parries) && canUseShield();
  }

  /** Returns whether nothing keeps the entity from raising a shield or parrying with one. */
  public boolean canUseShield() {
    return statusStateSet.stream().noneMatch(StatusState::preventsShielding);
  }

  /** Returns whether attacks do nothing to the entity. */
  public boolean isInvincible() {
    return statusStateSet.stream().anyMatch(StatusState::preventsHarm);
  }

  /**
   * Returns how many more ticks the entity is under a status of the given kind: 0 if it is not.
   *
   * @param type the kind of status
   */
  public int getStatusTicksLeft(StatusType type) {
    return statusStateSet.stream()
        .filter(status -> status.getClass() == type.create(1).getClass())
        .mapToInt(StatusState::getRemainingTicks)
        .max()
        .orElse(0);
  }

  /** Returns whether one of the entity's statuses blocks attacks, as a raised shield does. */
  public boolean isBlocking() {
    return statusStateSet.stream().anyMatch(StatusState::blocks);
  }

  /** Returns how much defense the entity's statuses add, all together. */
  public int getDefenseBonus() {
    return statusStateSet.stream().mapToInt(StatusState::getDefenseBonus).sum();
  }

  /** Returns how much magic resist the entity's statuses add, all together. */
  public int getMagicResistBonus() {
    return statusStateSet.stream().mapToInt(StatusState::getMagicResistBonus).sum();
  }

  /** Returns whether the entity can neither walk nor jump. */
  public boolean isHeldInPlace() {
    return statusStateSet.stream().anyMatch(StatusState::preventsMoving);
  }

  /** Returns whether the entity cannot jump, though it may walk. */
  public boolean isKeptFromJumping() {
    return statusStateSet.stream().anyMatch(StatusState::preventsJumping);
  }

  /**
   * Returns how much of its usual speed the entity walks at now: none if it cannot walk. In the
   * air it goes on at full speed whatever it does, such as attacking, as only a status holds it.
   */
  public double getWalkingShare() {
    if (isHeldInPlace() || isHovering()) {
      return 0;
    }
    return airborne ? 1 : state.getWalkingShare();
  }

  /**
   * Returns whether the entity may start using an item now: if it can act, or, if it may cut
   * an attack short, if it attacks and nothing else, such as a stun, keeps it from acting.
   *
   * @param cutsAttacksShort whether it may cut an attack short, as in the air after a hammer
   */
  public boolean canStartUsing(boolean cutsAttacksShort) {
    return canAttack() || cutsAttacksShort && state instanceof AttackState
        && !isKeptFromAttacking();
  }

  /** Returns whether the entity is free to attack: free to act, and not kept from attacking. */
  public boolean canAttack() {
    return canAct() && !isKeptFromAttacking();
  }

  /** Returns whether one of the entity's statuses keeps it from attacking, busy or not. */
  public boolean isKeptFromAttacking() {
    return statusStateSet.stream().anyMatch(StatusState::preventsAttacking);
  }

  /** Returns how many more ticks the attack or other action under way lasts: 0 for none. */
  public int getActionTicksLeft() {
    return state instanceof AttackState attack ? attack.getRemainingTicks() : 0;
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

  /**
   * Returns the way the movement keys held point, one of eight, whatever the entity does: the
   * way it faces if none are.
   *
   * @return how much is to the right and how much up, for a length of 1
   */
  public double[] getHeldWay() {
    double x = movement.getHorizontalDirection();
    double y = -movement.getVerticalDirection();
    if (x == 0 && y == 0) {
      x = getFacing().dx();
      y = getFacing().dy();
    }
    double length = Math.hypot(x, y);
    return new double[] {x / length, y / length};
  }

  /** Returns the way the entity faces: the way it goes, or went last. */
  public Direction getFacing() {
    return movement.getFacing();
  }

  /**
   * Returns the effective horizontal movement direction.
   */
  public int getHorizontalDirection() {
    return getWalkingShare() == 0 ? 0 : movement.getHorizontalDirection();
  }

  /**
   * Returns the effective vertical movement direction.
   */
  public int getVerticalDirection() {
    return getWalkingShare() == 0 ? 0 : movement.getVerticalDirection();
  }

  /** Returns whether the entity runs: it is asked to, and walks at its usual speed. */
  public boolean isRunning() {
    return movement.isRunning() && getWalkingShare() >= 1
        && statusStateSet.stream().noneMatch(StatusState::preventsRunning);
  }

  /** Starts walking up. */
  public void startMovingForward() {
    movement.start(Direction.UP);
  }

  /** Stops walking up. */
  public void stopMovingForward() {
    movement.stop(Direction.UP);
  }

  /** Starts walking down. */
  public void startMovingBackward() {
    movement.start(Direction.DOWN);
  }

  /** Stops walking down. */
  public void stopMovingBackward() {
    movement.stop(Direction.DOWN);
  }

  /** Starts walking left. */
  public void startMovingLeft() {
    movement.start(Direction.LEFT);
  }

  /** Stops walking left. */
  public void stopMovingLeft() {
    movement.stop(Direction.LEFT);
  }

  /** Starts walking right. */
  public void startMovingRight() {
    movement.start(Direction.RIGHT);
  }

  /** Stops walking right. */
  public void stopMovingRight() {
    movement.stop(Direction.RIGHT);
  }

  /** Starts running instead of walking. */
  public void startRunning() {
    movement.setRunning(true);
  }

  /** Stops running, back to walking. */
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
