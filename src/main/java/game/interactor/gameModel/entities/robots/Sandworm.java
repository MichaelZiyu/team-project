package game.interactor.gamemodel.entities.robots;

import game.data.LoadTextureBoundary;
import game.interactor.gamemodel.Sound;
import game.interactor.gamemodel.entities.EntityStats;
import game.interactor.gamemodel.entities.EntityType;
import game.interactor.gamemodel.entitystates.Grab;
import game.interactor.gamemodel.entitystates.StatusType;
import game.interactor.gamemodel.systems.inventorysystem.InventorySystem;
import game.interactor.gamemodel.systems.systemboundaries.Altitude;
import game.interactor.gamemodel.systems.systemboundaries.Collidable;
import game.interactor.gamemodel.systems.systemboundaries.Grabber;
import game.interactor.gamemodel.systems.systemboundaries.InteractiveEntity;
import game.interactor.interactions.Attack;
import game.interactor.interactions.GrabAttack;
import game.settings.GameSettings;

/**
 * A sandworm. While no player is within {@link GameSettings#SANDWORM_BREATHE_RANGE}, it keeps its
 * head out of the ground, breathing, still. Once one is, it goes under, where nothing reaches it,
 * seen only as sand stirring, and straight at them. Within {@link GameSettings#SANDWORM_LURK_RANGE}
 * it bursts out. It has no blow of its own: within reach, it rears up a moment and grabs ({@link
 * Grab#SANDWORM_BITE}), which a parry turns back. After each grab, once it can act again, it
 * waits {@link GameSettings#SANDWORM_GRAB_COOLDOWN} before the next. Whom it grabs it holds in its mouth, gnawing,
 * until it swallows them whole; unless they break free first, which throws it off them, stunned.
 */
public class Sandworm extends HostileMob implements Grabber {
  private static final long serialVersionUID = 1L;

  /** How it is under the ground: its animations of resting and moving there end in this. */
  static final String BURROWED = "burrowed";

  private static final String BREATHE = "breathe";
  private static final String DIVE = "dive";
  private static final String EMERGE = "emerge";

  /** Its pose of holding someone in its mouth, gnawing. */
  static final String HOLD = "hold";

  /** Its animation of swallowing whom it held. */
  static final String SWALLOW = "swallow";

  /** Its animation of being thrown off by whom it held. */
  static final String SHAKEN = "shaken";

  private enum Command {
    /** Its head out, breathing, still. */
    BREATHE,
    /** Going under the ground. */
    DIVE,
    /** Under the ground, going straight at a player. */
    PROWL,
    /** Coming out of the ground, to breathe or to grab. */
    EMERGE,
    /** Out of the ground, after a player within reach. */
    HUNT,
    /** Rearing up, about to grab. */
    WINDUP,
    /** Holding someone in its mouth. */
    HOLD,
    /** Swallowing whom it held. */
    SWALLOW,
    /** Thrown off, or stunned, until it can act again. */
    RECOVER
  }

  private transient Command command;

  /** What it does once out of the ground. */
  private transient Command afterEmerging;

  /** Whom it holds in its mouth; null while it holds no one. */
  private transient InteractiveEntity held;

  /** How many ticks it has held them for. */
  private transient int heldTicks;

  /**
   * Creates a sandworm, breathing.
   *
   * @param id its id
   * @param textureLoader loads its images
   */
  public Sandworm(String id, LoadTextureBoundary textureLoader) {
    super(new EntityStats(
        GameSettings.SANDWORM_HP,
        0,
        1,
        GameSettings.SANDWORM_WALKING_SPEED
    ), id, textureLoader);
    command = Command.BREATHE;
  }

  @Override
  public EntityType getType() {
    return EntityType.SANDWORM;
  }

  /** Under the ground, nothing reaches it, and it touches nobody. */
  @Override
  public Altitude getAltitude() {
    return BURROWED.equals(stateManager.getStance()) ? Altitude.UNDERGROUND : Altitude.GROUND;
  }

  @Override
  public void act(InteractiveEntity player) {
    if (command == null) { // Loaded from a save.
      command = Command.BREATHE;
      stateManager.setStance(null);
    }
    boolean far = !isNear(player, GameSettings.SANDWORM_BREATHE_RANGE);
    switch (command) {
      case BREATHE -> {
        stand();
        if (!far) {
          dive();
        } else if (!stateManager.isPosing(BREATHE)) {
          stateManager.startPose(BREATHE);
        }
      }
      case DIVE -> {
        if (!stateManager.isBusy()) {
          stateManager.setStance(BURROWED);
          command = Command.PROWL;
        }
      }
      case PROWL -> {
        if (far) {
          emerge(Command.BREATHE);
        } else if (isNear(player, GameSettings.SANDWORM_LURK_RANGE)) {
          emerge(Command.HUNT);
        } else {
          walkTowards(player);
        }
      }
      case EMERGE -> {
        if (!stateManager.isBusy()) {
          command = afterEmerging;
        }
      }
      case HUNT -> hunt(player, far);
      case WINDUP -> grabOnceReared();
      case HOLD -> keepHolding();
      case SWALLOW, RECOVER -> {
        stand();
        if (stateManager.canAct()) {
          startCooldown(); // Whether its grab missed, was parried or shaken off, it rests anew.
          command = Command.HUNT;
        }
      }
      default -> {
        // Nothing to do.
      }
    }
  }

  /**
   * Out of the ground: grabs a player within reach, goes after one a little further, and goes
   * back under for one further still, or to breathe if none is near.
   */
  private void hunt(InteractiveEntity player, boolean far) {
    if (far) {
      command = Command.BREATHE;
    } else if (!stateManager.canAct()) {
      stand();
      startCooldown(); // Its rest before the next grab starts only once it can act again.
    } else if (!isNear(player, GameSettings.SANDWORM_SURFACE_RANGE)) {
      dive();
    } else if (isNear(player, GameSettings.SANDWORM_GRAB_RANGE)) {
      stand();
      face(player);
      if (canAttack()) {
        rearUp();
      }
    } else {
      pursue(player);
    }
  }

  /** Rears up, its mouth opening, a moment before it grabs: the time to parry it. */
  private void rearUp() {
    stateManager.perform(stateManager.facing("attack") + "-" + InventorySystem.EMPTY_HANDS,
        GameSettings.SANDWORM_GRAB_WINDUP_TICKS);
    makeSound(Sound.SANDWORM_BITE);
    command = Command.WINDUP;
  }

  /** Grabs once it has reared up, unless something, such as a stun, cut it short. */
  private void grabOnceReared() {
    if (stateManager.isBusy()) {
      return;
    }
    if (stateManager.canAct()) {
      strike();
    }
    command = Command.RECOVER;
  }

  /**
   * Gnaws on whom it holds, staying where it is, and swallows them once they have had their time
   * to break free: they die once it has.
   */
  private void keepHolding() {
    stand();
    if (held == null || !held.isCollidable() || held.getStats().getHp() <= 0) {
      letGo();
      command = Command.RECOVER;
      return;
    }
    face(held);
    heldTicks++;
    if (heldTicks >= GameSettings.SANDWORM_GRAB_TICKS) {
      letGo();
      stateManager.perform(SWALLOW, GameSettings.SANDWORM_SWALLOW_TICKS);
      makeSound(Sound.SANDWORM_SWALLOW);
      command = Command.SWALLOW;
    }
  }

  private void letGo() {
    held = null;
    stateManager.endPose();
  }

  @Override
  public void hold(InteractiveEntity target) {
    held = target;
    heldTicks = 0;
    stand();
    face(target);
    makeSound(Sound.SANDWORM_BITE);
    stateManager.cancelCharge();
    stateManager.endPose();
    stateManager.takePose(HOLD);
    command = Command.HOLD;
  }

  /**
   * Whom it held broke free: it is thrown off away from them, shaken, and stunned a while.
   */
  @Override
  public void loseHold(InteractiveEntity target) {
    if (held == null || !held.getId().equals(target.getId())) {
      return;
    }
    letGo();
    double right = getLocation()[0] - target.getLocation()[0];
    double up = getLocation()[1] - target.getLocation()[1];
    double length = Math.hypot(right, up);
    double repel = GameSettings.SANDWORM_ESCAPE_REPEL;
    if (length > 0) {
      knockBack(right / length * repel, up / length * repel);
    } else {
      knockBack(-stateManager.getFacing().dx() * repel, -stateManager.getFacing().dy() * repel);
    }
    giveStatus(StatusType.STUN, GameSettings.SANDWORM_ESCAPE_STUN_TICKS);
    stateManager.perform(SHAKEN); // Seen while the stun's stars come round.
    command = Command.RECOVER;
  }

  @Override
  protected boolean holds(Collidable other) {
    return held == other;
  }

  /** Goes under the ground, unless something keeps it from acting. */
  private void dive() {
    stand();
    if (!stateManager.isStunned()) {
      stateManager.endPose();
      stateManager.perform(DIVE);
      makeSound(Sound.SANDWORM_DIVE);
      command = Command.DIVE;
    }
  }

  /** Comes out of the ground: the moment it starts to, it can be reached. */
  private void emerge(Command then) {
    stand();
    stateManager.setStance(null);
    stateManager.perform(EMERGE);
    makeSound(Sound.SANDWORM_EMERGE);
    afterEmerging = then;
    command = Command.EMERGE;
  }

  @Override
  protected Sound getStepSound() {
    return Sound.SANDWORM_BURROW;
  }

  @Override
  protected Sound getAttackSound() {
    return Sound.SANDWORM_BITE;
  }

  @Override
  protected int getAttackCooldown() {
    return GameSettings.SANDWORM_GRAB_COOLDOWN;
  }

  /** Its grab: it has no other attack. */
  @Override
  protected Attack getAttack() {
    return new GrabAttack(Grab.SANDWORM_BITE, GameSettings.SANDWORM_GRAB_RANGE);
  }

  @Override
  public int getWidth() {
    return GameSettings.SANDWORM_WIDTH;
  }

  @Override
  public int getHeight() {
    return GameSettings.SANDWORM_HEIGHT;
  }

  @Override
  public void loadTexture() {
    stateManager.loadTexture("textures/mobs/sandworm", getWidth(), getHeight());
  }

  @Override
  protected int getBaseDefense() {
    return GameSettings.SANDWORM_DEFENSE;
  }

  @Override
  protected int getBaseMagicResist() {
    return GameSettings.SANDWORM_MAGIC_RESIST;
  }
}
