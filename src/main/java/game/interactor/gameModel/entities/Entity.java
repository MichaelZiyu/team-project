package game.interactor.gamemodel.entities;

import game.data.LoadTextureBoundary;
import game.interactor.gamemodel.Skin;
import game.interactor.gamemodel.Sound;
import game.interactor.gamemodel.Texture;
import game.interactor.gamemodel.entitystates.KnockedBackState;
import game.interactor.gamemodel.entitystates.EntityStateMachine;
import game.interactor.gamemodel.entitystates.Grab;
import game.interactor.gamemodel.entitystates.InWaterState;
import game.interactor.gamemodel.entitystates.StatusState;
import game.interactor.gamemodel.entitystates.StatusType;
import game.interactor.gamemodel.entitystates.SystemStatus;
import game.interactor.gamemodel.entitystates.TargetLock;
import game.interactor.gamemodel.systems.InteractiveSystem;
import game.interactor.gamemodel.systems.inventorysystem.Inventory;
import game.interactor.gamemodel.systems.systemboundaries.Altitude;
import game.interactor.gamemodel.systems.systemboundaries.Collidable;
import game.interactor.gamemodel.systems.systemboundaries.InteractiveEntity;
import game.interactor.outputdata.commands.GrabCommand;
import game.interactor.outputdata.commands.SoundCommand;
import game.interactor.outputdata.commands.StatusCommand;
import game.settings.GameSettings;
import java.io.Serializable;
import java.util.List;

/** Physics body with inventory, statistics and a movement/status state manager. */
public abstract class Entity extends PhysicsBody implements Serializable, InteractiveEntity {
  private static final long serialVersionUID = 1L;

  protected EntityStats stats;

  String id;

  Inventory inventory;

  protected EntityStateMachine stateManager;

  private boolean dead;

  /** How another computer moves this entity; null while this computer decides about it. */
  private transient RemoteMotion remoteMotion;

  /** How high another computer says this entity is in the air; null while on the ground. */
  private transient Double remoteElevation;

  /** How many ticks are left until the next step is heard. */
  private transient int stepTicks;

  /** Another's grab holding this entity; null while none does. */
  private transient Hold hold;

  /**
   * Creates an entity.
   *
   * @param stats its statistics, such as its hp
   * @param id its id, unique in the world
   * @param textureLoader loads its images
   */
  public Entity(EntityStats stats, String id, LoadTextureBoundary textureLoader) {
    this.stats = stats;
    this.id = id;
    this.stateManager = new EntityStateMachine(textureLoader);
    startInteracting();
  }

  /**
   * Lets other entities interact with this one. New entities already
   * do; one loaded from a save has to start again.
   */
  public final void startInteracting() {
    InteractiveSystem.register(this);
  }

  /** Ends this entity's interactions, because it died or left the world. */
  public final void stopInteracting() {
    InteractiveSystem.unregister(this);
  }

  /**
   * Starts the animation of attacking with an item the way the entity faces, standing still
   * until it is over. Does nothing if the entity cannot act, such as while already attacking.
   *
   * @param item the item's name
   * @return whether the attack started
   */
  public boolean startAttack(String item) {
    boolean started = stateManager.startAttack(item);
    applyMovementState();
    return started;
  }

  /**
   * Starts charging an item for a number of ticks, walking slowly, if the entity can act.
   * Started in the air, it hangs there instead, unable to walk, until the charge is let go of
   * or cancelled; there it may cut short an attack to start charging at once.
   *
   * @param spec how long it charges, how fast it walks meanwhile and which enemies it aims at
   * @param onCharged run once it is charged
   * @return whether the entity started charging
   */
  public boolean startCharging(String item, ChargeSpec spec, Runnable onCharged) {
    TargetLock lock = new TargetLock(
        this, () -> InteractiveSystem.findEnemies(this, spec.lockRange()),
        spec.prefersAir()
            ? enemy -> enemy.getAltitude() == Altitude.AIR
            : enemy -> true);
    boolean started = stateManager.startCharging(
        item, spec.ticks(), spec.walkingShare(), lock, !isOnGround(), onCharged);
    applyMovementState();
    return started;
  }

  @Override
  public void makeSound(Sound sound) {
    if (isCollidable()) {
      double[] location = getLocation();
      InteractiveSystem.announce(new SoundCommand(sound, getSkin(), location[0], location[1]));
    } else {
      InteractiveSystem.play(sound, getSkin(), this); // In a cave, where nobody else hears it.
    }
  }

  /**
   * Makes the sound of steps, each tick, while the entity walks.
   *
   * @param walking whether it walks on the ground now
   */
  public void soundSteps(boolean walking) {
    if (!walking) {
      stepTicks = 0;
    } else if (stepTicks > 0) {
      stepTicks--;
    } else {
      Sound step = getStepSound();
      if (step == null) {
        return;
      }
      // Every computer sees who walks, so there is no need to tell them.
      InteractiveSystem.play(step, getSkin(), this);
      stepTicks = stateManager.isRunning()
          ? GameSettings.RUNNING_STEP_TICKS : GameSettings.STEP_TICKS;
    }
  }

  /** A charge that hovers holds its user in the air. */
  @Override
  protected boolean isHeldInAir() {
    return stateManager.isHovering();
  }

  @Override
  public void takeDamage(int damage) {
    if (damage > 0 && stats.getHp() > 0) {
      makeSound(isBlocking() ? Sound.BLOCK : Sound.HURT);
    }
    stats.takeDamage(damage);
  }

  /** Its defense: its own, and as much again as its statuses, such as a raised shield, add. */
  @Override
  public final int getDefense() {
    return getBaseDefense() + stateManager.getDefenseBonus();
  }

  /** Its magic resist: its own, and as much again as its statuses add. */
  @Override
  public final int getMagicResist() {
    return getBaseMagicResist() + stateManager.getMagicResistBonus();
  }

  /** Returns how many hp the entity takes off every physical hit of its own, under no status. */
  protected int getBaseDefense() {
    return 0;
  }

  /** Returns what percentage of every magic hit the entity takes off of its own. */
  protected int getBaseMagicResist() {
    return 0;
  }

  @Override
  public boolean isParrying() {
    return stateManager.isParrying();
  }

  @Override
  public boolean isInvincible() {
    return stateManager.isInvincible();
  }

  /** Knocked back anywhere, it cannot attack for a moment, afresh with every knockback. */
  @Override
  public void knockBack(double x, double y) {
    super.knockBack(x, y);
    if (x != 0 || y != 0) {
      // Only attacking is kept from it: how it moves is no different.
      stateManager.addStatus(new KnockedBackState(GameSettings.KNOCKED_BACK_TICKS));
    }
  }

  @Override
  public boolean isBlocking() {
    return stateManager.isBlocking();
  }

  /** Does nothing: only players gain experience. */
  @Override
  public void gainExp(int amount) {
  }

  @Override
  public void addStatus(StatusState status) {
    stateManager.addStatus(status);
    applyMovementState();
  }

  @Override
  public void giveStatus(StatusType type, int ticks) {
    addStatus(type.create(ticks));
    InteractiveSystem.announce(new StatusCommand(type, getId(), ticks));
  }

  @Override
  public void grabbedBy(InteractiveEntity holder, Grab grab) {
    if (hold != null) {
      return;
    }
    // Held in front of the holder, the way it was from them when grabbed.
    double right = getLocation()[0] - holder.getLocation()[0];
    double up = getLocation()[1] - holder.getLocation()[1];
    double length = Math.hypot(right, up);
    double wayRight = length == 0 ? 1 : right / length;
    double wayUp = length == 0 ? 0 : up / length;
    List<SystemStatus> statuses = grab.statuses(() -> {
      double[] at = holder.getLocation();
      return new double[] {
        at[0] + wayRight * grab.getReach(), at[1] + wayUp * grab.getReach()};
    });
    statuses.forEach(this::addStatus);
    hold = new Hold(grab, holder, statuses);
  }

  @Override
  public boolean isGrabbed() {
    return hold != null;
  }

  /** Returns the grab holding this entity, or null while none does. */
  public Hold getHold() {
    return hold;
  }

  /**
   * Struggles against the grab holding the entity, if one does, as the shield key is pressed
   * once. Enough presses break it: every status it put the entity under ends, its holder is
   * thrown off, and everyone sees the entity burst free.
   */
  public void struggle() {
    if (hold == null) {
      return;
    }
    hold.struggle();
    if (hold.isBrokenFree()) {
      Hold broken = hold;
      endHold();
      giveStatus(StatusType.BREAK_FREE, GameSettings.BREAK_FREE_TICKS);
      makeSound(Sound.BREAK_FREE);
      InteractiveSystem.announce(new GrabCommand(broken.getHolder().getId(), getId(),
          broken.getGrab(), GrabCommand.Phase.ESCAPED));
    }
  }

  private void endHold() {
    hold.release(stateManager);
    hold = null;
  }

  /**
   * Keeps up a grab holding the entity: once its time to break free runs out, everyone is told
   * what that leads to, such as being swallowed; it lets go once it no longer holds.
   */
  private void checkHold() {
    if (hold == null) {
      return;
    }
    if (hold.tick()) {
      Grab grab = hold.getGrab();
      giveStatus(grab.getUnescaped(), grab.getUnescapedTicks());
    }
    if (hold.isOver(stateManager.getStatuses())) {
      endHold();
    }
  }

  /** Returns whether the entity is held by another, or holds it, so they never push apart. */
  @Override
  public boolean isAttachedTo(Collidable other) {
    return hold != null && hold.isHeldBy(other) || holds(other);
  }

  /** Returns whether the entity holds another in its grab. Only those that grab do. */
  protected boolean holds(Collidable other) {
    return false;
  }

  /** Nobody goes after one not seen at all, such as swallowed. */
  @Override
  public boolean isTargetable() {
    return InteractiveEntity.super.isTargetable() && !isHidden();
  }

  /** Returns whether the entity is not seen at all, such as while swallowed. */
  public boolean isHidden() {
    return stateManager.hidesBody();
  }

  /** Jumps, unless something keeps the entity from jumping. */
  @Override
  public void jump() {
    if (!stateManager.isKeptFromJumping()) {
      boolean onGround = isOnGround();
      super.jump();
      if (onGround && !isOnGround()) {
        makeSound(getJumpSound());
      }
    }
  }

  /** Returns the sound of the entity's steps, or null for none. */
  protected Sound getStepSound() {
    return Sound.STEP;
  }

  /** Returns the sound of the entity jumping. */
  protected Sound getJumpSound() {
    return Sound.JUMP;
  }

  /**
   * Returns this entity's inventory, making an empty one if it has none yet (as in saves made
   * before inventories held anything).
   *
   * @return the inventory
   */
  public Inventory getInventory() {
    if (inventory == null) {
      inventory = new Inventory();
    }
    return inventory;
  }

  /** Returns what kind of entity this is. */
  public abstract EntityType getType();

  @Override
  public boolean isLocal() {
    return remoteMotion == null;
  }

  /**
   * Follows another computer, which decides about this entity from now on. The
   * first time, the entity appears where it is told; after that, it glides there.
   *
   * @param x the middle of its feet, in world pixels
   * @param y the bottom of its feet, in world pixels
   */
  public void follow(double x, double y) {
    if (remoteMotion == null) {
      remoteMotion = new RemoteMotion();
      setLocation(x, y);
    }
    remoteMotion.setTarget(x, y);
  }

  /**
   * Shows this entity as high as another computer reports, such as in the middle of a jump.
   *
   * @param elevation how high its feet are, in pixels; null to stand on the ground under it
   */
  public void followElevation(Double elevation) {
    remoteElevation = elevation;
  }

  /**
   * Shows the animation another computer reports, such as walking left or standing.
   *
   * @param animation the animation's folder name, such as "moveleft"
   */
  public void show(String animation) {
    if (!animation.equals(stateManager.getAnimationName())) {
      stateManager.setState(animation);
    }
  }

  /** Checks whether this entity has died. */
  public void updateDead() {
    dead = stats.getHp() == 0;
  }

  public boolean isDead() {
    return dead;
  }

  /** Moves the entity before advancing movement and status animations. */
  @Override
  public void tick() {
    if (isLocal()) {
      super.tick();
      double[] anchor = stateManager.getAnchor();
      if (anchor != null) { // Held there, whatever moved it.
        setLocation(anchor[0], anchor[1]);
        knockBack(0, 0);
      }
    } else {
      remoteMotion.move(this, stats.getWalkingSpeed() * stats.getRunCoefficient());
      // Their own computer moves them across; here they stand on the ground under them,
      // unless it says they are in the air.
      if (remoteElevation == null) {
        settle();
      } else {
        setElevation(remoteElevation);
      }
    }
    stateManager.setAirborne(!isOnGround());
    stateManager.observeHp(stats.getHp());
    loseHp(); // Every tick a status lasts, before it runs out.
    stateManager.tick();
    checkHold();
    if (isLocal() && stateManager.isHovering()
        && stateManager.getStatusTicksLeft(StatusType.INVINCIBLE) <= 1) {
      // Charging up where a hammer threw it: renewed until the charge is over, never
      // cutting a longer invincibility short.
      giveStatus(StatusType.INVINCIBLE, GameSettings.HOVER_INVINCIBLE_TICKS);
    }
    if (isInWater()) {
      // For the next tick only: given again every tick it is still in water.
      stateManager.addStatus(new InWaterState(1));
    }
    applyMovementState();
    if (isCollidable()) { // In a cave, it moves another way.
      soundSteps(isOnGround() && (stateManager.getHorizontalDirection() != 0
          || stateManager.getVerticalDirection() != 0));
    }
  }

  /** Loses the hp its statuses take, such as to dark magic, unless nothing can hurt it. */
  private void loseHp() {
    double loss = stateManager.getHpLossPerTick(stats.getHp());
    // Its own computer decides; the others are told its hp.
    if (loss > 0 && isLocal() && !isInvincible()) {
      stats.takeDamage(loss);
    }
  }

  /**
   * Converts the current movement state into physical velocity.
   * Diagonal movement is normalized to maintain a constant speed.
   */
  protected final void applyMovementState() {
    double x = stateManager.getHorizontalDirection();
    double y = -stateManager.getVerticalDirection();

    double length = Math.hypot(x, y);

    if (length > 0) {
      x /= length;
      y /= length;
    }

    double speed = stats.getWalkingSpeed() * stateManager.getWalkingShare();
    setVelocity(new double[] {x * speed, y * speed});

    setVelocityCoefficient(stateManager.isRunning() ? stats.getRunCoefficient() : 1.0);
    setStatusSpeedCoefficient(stateManager.getStatusSpeedCoefficient());
  }

  /** Initializes the textures needed to display this entity. */
  public abstract void loadTexture();

  /**
   * Sets what loads the entity's images, as after loading a save.
   *
   * @param loader loads the images
   */
  public void setTextureLoader(LoadTextureBoundary loader) {
    this.stateManager.setTextureLoader(loader);
  }

  @Override
  public String getId() {
    return id;
  }

  /** Returns the skin the entity is seen and heard with. Only players have others than this. */
  public Skin getSkin() {
    return Skin.DEFAULT;
  }

  /**
   * Returns whether the entity is hidden, such as under the ground: nothing is shown over it,
   * neither its statistics nor its statuses.
   */
  public boolean isConcealed() {
    return getAltitude() == Altitude.UNDERGROUND || isHidden();
  }

  /** Returns what is written above the entity, over its statistics; null for nothing. */
  public String getNameTag() {
    return null;
  }

  @Override
  public EntityStats getStats() {
    return stats;
  }

  /**
   * Returns the entity's movement and animation state, such as which
   * way it is trying to go.
   *
   * @return the entity's state machine
   */
  public EntityStateMachine getStateMachine() {
    return stateManager;
  }

  public Texture getTexture() {
    return stateManager.getTexture();
  }
}
