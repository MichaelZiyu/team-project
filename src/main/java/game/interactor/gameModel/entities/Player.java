package game.interactor.gamemodel.entities;

import game.data.LoadTextureBoundary;
import game.interactor.gamemodel.Skin;
import game.interactor.gamemodel.Sound;
import game.interactor.gamemodel.entitystates.StatusState;
import game.interactor.gamemodel.entitystates.StatusType;
import game.interactor.gamemodel.items.UsableItem;
import game.interactor.gamemodel.items.weapons.Weapon;
import game.interactor.gamemodel.items.weapons.WeaponKind;
import game.interactor.gamemodel.systems.InteractiveSystem;
import game.interactor.gamemodel.systems.inventorysystem.Arsenal;
import game.interactor.gamemodel.systems.inventorysystem.Inventory;
import game.interactor.gamemodel.systems.inventorysystem.InventorySystem;
import game.interactor.gamemodel.systems.inventorysystem.Wielding;
import game.interactor.gamemodel.systems.systemboundaries.Altitude;
import game.interactor.gamemodel.systems.systemboundaries.FixtureUser;
import game.interactor.gamemodel.systems.systemboundaries.Team;
import game.interactor.gamemodel.systems.systemboundaries.WorldSpot;
import game.settings.GameSettings;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.util.LinkedHashSet;
import java.util.List;

/** A player: the one played on this computer, or another. */
public class Player extends Entity implements SkinWearer, FixtureUser {
  private static final long serialVersionUID = 1L;

  /** Names the animation of gaining a level. */
  private static final String LEVEL_UP = "levelup";

  private Skin skin = Skin.DEFAULT;

  /** This computer's player's weapons; another's are known only by what they carry. */
  private Arsenal arsenal = new Arsenal();

  /**
   * Where the player comes back to life: the middle of their feet, x then y, in world pixels.
   * The world's origin until they light a save point.
   */
  private double[] respawnPoint = new double[2];

  /** The save points they lit, by where they come back to life at each, in the order lit. */
  private LinkedHashSet<WorldSpot> litSavePoints = new LinkedHashSet<>();

  /** The save point they asked to travel from, until the world offers them the ways; or null. */
  private transient WorldSpot travelFrom;

  /** What the player carries at hand, as everyone sees it. */
  private transient Wielding wielding = Wielding.BARE_HANDS;

  /**
   * How much of the wait before the weapon in hand is ready again is left, as another player's
   * computer reports it: a share, 0 once it is ready.
   */
  private transient double reportedCooldown;

  /**
   * How far another player's weapon in hand is charged, as their computer reports it: from 0
   * to 1.
   */
  private transient double reportedCharge;

  private transient ShieldSkill shield;

  /** Whether the keys are held down: the system repeats their presses meanwhile. */
  private transient boolean attackHeld;
  private transient boolean shieldHeld;
  private transient boolean interactHeld;

  /** What the server calls this computer's player; null while not in multiplayer. */
  private transient String serverId;

  /**
   * Creates a player with a player's statistics.
   *
   * @param id the player's id
   * @param textureLoader loads the player's images
   */
  public Player(String id, LoadTextureBoundary textureLoader) {
    super(new EntityStats(
        GameSettings.PLAYER_HP,
        GameSettings.PLAYER_ATTACK,
        GameSettings.PLAYER_RUN_COEFFICIENT,
        GameSettings.PLAYER_WALKING_SPEED
    ), id, textureLoader);
    prepare();
  }

  private void readObject(ObjectInputStream input) throws IOException, ClassNotFoundException {
    input.defaultReadObject();
    if (skin == null) {
      skin = Skin.DEFAULT; // Saved before there were skins.
    }
    if (arsenal == null) {
      arsenal = new Arsenal(); // Saved before weapons were kept apart; its own come in.
    }
    if (respawnPoint == null) {
      respawnPoint = new double[2]; // Saved before there were save points.
    }
    if (litSavePoints == null) {
      // Saved while each player lit one save point at most: the one they respawn at.
      litSavePoints = new LinkedHashSet<>();
      if (respawnPoint[0] != 0 || respawnPoint[1] != 0) {
        litSavePoints.add(new WorldSpot(respawnPoint[0], respawnPoint[1]));
      }
    }
    wielding = Wielding.BARE_HANDS;
    prepare();
  }

  /** Sets up everything that is not saved. */
  private void prepare() {
    shield = new ShieldSkill(stateManager);
    takeUpFromArsenal();
  }

  /** Takes what every player starts with, unless they already have something. */
  public void takeStartingItems() {
    InventorySystem.giveStartingItems(getInventory(), arsenal);
    takeUpFromArsenal();
  }

  /**
   * Comes back to life where they last lit a save point, or else at the world's origin, with
   * full hp and under no status.
   */
  public void respawn() {
    stateManager.reset();
    prepare(); // The shield is no longer raised.
    stats.restore();
    setLocation(respawnPoint[0], respawnPoint[1]);
    setElevation(0); // On the ground there, however high it is.
    knockBack(0, 0);
    applyMovementState();
  }

  @Override
  public void setRespawnPoint(double x, double y) {
    respawnPoint = new double[] {x, y};
  }

  @Override
  public double[] getRespawnPoint() {
    return respawnPoint.clone();
  }

  /**
   * Holds the shield up while it blocks or parries; another computer's player while they are
   * seen holding it up, as their computer reports.
   */
  @Override
  public boolean isShieldRaised() {
    return isLocal() ? super.isShieldRaised() : ShieldSkill.isSeenRaised(stateManager);
  }

  @Override
  public void lightSavePoint(WorldSpot spot) {
    litSavePoints.remove(spot); // Last lit, last in order.
    litSavePoints.add(spot);
    setRespawnPoint(spot.x(), spot.y());
  }

  @Override
  public boolean hasLit(WorldSpot spot) {
    return litSavePoints.contains(spot);
  }

  @Override
  public List<WorldSpot> getLitSavePoints() {
    return List.copyOf(litSavePoints);
  }

  /**
   * Shows the save points another player lit as their computer reports them.
   *
   * @param spots where they come back to life at each, in the order lit
   */
  public void followLitSavePoints(List<WorldSpot> spots) {
    litSavePoints = new LinkedHashSet<>(spots);
  }

  @Override
  public void askToTravelFrom(WorldSpot from) {
    travelFrom = from;
  }

  /**
   * Returns the save point the player asked to travel from, and forgets the asking.
   *
   * @return where they come back to life at it, or null if they did not ask
   */
  public WorldSpot takeTravelRequest() {
    WorldSpot from = travelFrom;
    travelFrom = null;
    return from;
  }

  /**
   * Travels to a lit save point: stands beside it, on the ground, and comes back to life there
   * from now on, as if they lit it.
   *
   * @param spot where they come back to life at it
   */
  public void travelTo(WorldSpot spot) {
    lightSavePoint(spot);
    setLocation(spot.x(), spot.y());
    setElevation(0);
    knockBack(0, 0);
  }

  /** Returns this computer's player's weapons. */
  public Arsenal getArsenal() {
    return arsenal;
  }

  /**
   * Carries what the arsenal has at hand. A weapon being charged as another is taken in hand
   * keeps its charge, to go on with when it is charged again.
   */
  private void takeUpFromArsenal() {
    Wielding next = arsenal.getWielding();
    if (!next.held().equals(wielding.held())) {
      stateManager.keepChargeAside();
    }
    wield(next);
  }

  /**
   * Carries weapons at hand, such as what another player's computer reports.
   *
   * @param wielding the weapons, and which is in hand
   */
  public void wield(Wielding wielding) {
    this.wielding = wielding;
  }

  /** Returns what the player carries at hand. */
  public Wielding getWielding() {
    return wielding;
  }

  /** Returns the weapon in hand, or bare hands. */
  public Weapon getHeldItem() {
    return InventorySystem.getWeapon(wielding.held());
  }

  /**
   * Returns how much of the wait before the weapon in hand may be used again is left, as a share
   * of all of it: 1 as it starts, 0 once it is ready. Another player's is as their computer
   * reports.
   */
  public double getCooldownLeft() {
    return isLocal() ? getHeldItem().getCooldownLeft(this) : reportedCooldown;
  }

  /**
   * Returns how much of the rest before the shield can be raised again is left, as a share of
   * all of it: 1 as it is lowered, 0 once it is ready.
   */
  public double getShieldCooldownLeft() {
    return shield.getCooldownLeft();
  }

  /**
   * Returns how much longer the shield can be held up, as a share of all of it: 1 as it is
   * raised, down to 0, when it gets too heavy; 0 while it is not raised.
   */
  public double getShieldTimeLeft() {
    return shield.getTimeLeft();
  }

  /**
   * Shows the wait before the weapon in hand is ready again as another player's computer
   * reports it.
   *
   * @param shareLeft how much of it is left, as a share of all of it
   */
  public void followCooldown(double shareLeft) {
    reportedCooldown = shareLeft;
  }

  /**
   * Returns how far the weapon in hand is charged: from 0 as charging starts to 1 once it is
   * charged, until let go of; 0 while not charging. Another player's is as their computer
   * reports.
   */
  public double getChargeProgress() {
    return isLocal() ? stateManager.getChargeProgress() : reportedCharge;
  }

  /**
   * Shows how far the weapon in hand is charged as another player's computer reports it.
   *
   * @param progress from 0 to 1, 1 once charged
   */
  public void followCharge(double progress) {
    reportedCharge = progress;
  }

  /**
   * Takes the weapon of a kind carried at hand in hand, such as the ranged one; with that kind
   * in hand already, the next of that kind.
   */
  public void takeUp(WeaponKind kind) {
    arsenal.takeUp(kind);
    takeUpFromArsenal();
  }

  /**
   * Carries another weapon of a kind at hand and takes it in hand. With no weapon there, it
   * takes the one of that kind it carries in hand anyway.
   *
   * @param index which of the weapons of that kind, from 0
   */
  public void takeUp(WeaponKind kind, int index) {
    arsenal.takeUp(kind, index);
    takeUpFromArsenal();
  }

  /**
   * Uses the item in a hotbar slot straight away, such as drinking a potion, leaving the weapon
   * in hand. An empty slot, or an item that cannot be used so, does nothing.
   *
   * @param slot the slot, from 0 (leftmost)
   */
  public void useSlot(int slot) {
    Inventory inventory = getInventory();
    if (InventorySystem.getItem(inventory.getStack(slot).item()) instanceof UsableItem item
        && item.useBy(this)) {
      inventory.remove(slot, 1);
    }
  }

  @Override
  public void tick() {
    super.tick();
    shield.tick();
  }

  /**
   * Uses the weapon in hand. Thrown up by a hammer, the player may cut its attack short to use
   * another weapon at once; the weapon itself refuses to be used in the air if it cannot be.
   * Held down, the attack key never lowers a shield raised meanwhile.
   */
  public void attack() {
    boolean repeated = attackHeld;
    attackHeld = true;
    if (repeated && shieldHeld) {
      return; // The attack key held down does not lower the shield; pressing it again does.
    }
    if (stateManager.canStartUsing(isBouncing())
        && (!repeated || getHeldItem().isUsedRepeatedly())) {
      shield.lower();
      getHeldItem().use(this);
    }
  }

  /**
   * Uses the nearest fixture within reach, such as lighting a save point: once each time the key is
   * pressed, and never while dead.
   */
  public void interact() {
    boolean repeated = interactHeld;
    interactHeld = true;
    if (!repeated && stats.getHp() > 0) {
      InteractiveSystem.interact(this);
    }
  }

  /** Lets go of the interact key, to use something again with the next press. */
  public void letGoOfInteract() {
    interactHeld = false;
  }

  /** Lets go of the item in hand, such as releasing a charged staff. */
  public void stopAttacking() {
    attackHeld = false;
    getHeldItem().release(this);
  }

  /** Changes the item in hand, such as a charged staff to keep its charge. */
  public void transformItem() {
    getHeldItem().transform(this);
  }

  /**
   * Rewards a parry: nothing can hurt the player and every harmful status is purified, for a
   * moment. The parry ends at once, while the shield stays up as long as it is held.
   */
  @Override
  public void parried() {
    giveStatus(StatusType.INVINCIBLE, GameSettings.PARRY_REWARD_TICKS);
    giveStatus(StatusType.PURIFY, GameSettings.PARRY_REWARD_TICKS);
    shield.endParried();
    applyMovementState();
  }

  /**
   * A player in the air, such as jumping, is out of reach of every blow from the ground: only
   * bullets hit them there, and they pass over whoever is on it.
   */
  @Override
  public Altitude getAltitude() {
    return isOnGround() ? Altitude.GROUND : Altitude.AIR;
  }

  /**
   * Raises the shield, if it is not already held up. Held by a grab, the player struggles
   * against it instead, once each time the key is pressed.
   */
  public void raiseShield() {
    if (isGrabbed()) {
      if (!shieldHeld) {
        struggle();
      }
      shieldHeld = true;
      return;
    }
    if (!shieldHeld && shield.raise()) {
      makeSound(Sound.SHIELD);
      applyMovementState();
    }
    shieldHeld = true;
  }

  /** Lowers the shield. */
  public void lowerShield() {
    shieldHeld = false;
    shield.lower();
  }

  /** Gains experience. A new level comes with items, and a moment in which nothing hurts. */
  @Override
  public void gainExp(int amount) {
    int levels = stats.gainExp(amount);
    if (levels == 0) {
      return;
    }
    InventorySystem.giveLevelItems(getInventory(), levels);
    shield.lower();
    stateManager.perform(LEVEL_UP);
    makeSound(Sound.LEVEL_UP);
    giveStatus(StatusType.INVINCIBLE, GameSettings.INVINCIBLE_TICKS);
  }

  /**
   * A status that keeps the player from acting or from shielding, such as a bind, lowers the
   * shield once it takes hold: not one kept off, as by being purified.
   */
  @Override
  public void addStatus(StatusState status) {
    super.addStatus(status);
    if ((status.preventsActing() || status.preventsShielding())
        && stateManager.getStatuses().contains(status)) {
      shield.lower();
    }
  }

  public void setServerId(String serverId) {
    this.serverId = serverId;
  }

  /** Returns the player's ID on the server, which others are called by here too. */
  @Override
  public String getNameTag() {
    return isLocal() ? serverId : getId();
  }

  @Override
  public EntityType getType() {
    return EntityType.PLAYER;
  }

  @Override
  public Team getTeam() {
    return Team.PLAYERS;
  }

  @Override
  public int getWidth() {
    return GameSettings.PLAYER_WIDTH;
  }

  @Override
  public int getHeight() {
    return GameSettings.PLAYER_HEIGHT;
  }

  /** Starts walking up. */
  public void startMovingForward() {
    stateManager.startMovingForward();
  }

  /** Stops walking up. */
  public void stopMovingForward() {
    stateManager.stopMovingForward();
  }

  /** Starts walking down. */
  public void startMovingBackward() {
    stateManager.startMovingBackward();
  }

  /** Stops walking down. */
  public void stopMovingBackward() {
    stateManager.stopMovingBackward();
  }

  /** Starts walking left. */
  public void startMovingLeft() {
    stateManager.startMovingLeft();
  }

  /** Stops walking left. */
  public void stopMovingLeft() {
    stateManager.stopMovingLeft();
  }

  /** Starts walking right. */
  public void startMovingRight() {
    stateManager.startMovingRight();
  }

  /** Stops walking right. */
  public void stopMovingRight() {
    stateManager.stopMovingRight();
  }

  /** Starts running instead of walking. */
  public void startRunning() {
    stateManager.startRunning();
  }

  /** Stops running, back to walking. */
  public void stopRunning() {
    stateManager.stopRunning();
  }

  @Override
  public Skin getSkin() {
    return skin;
  }

  /** Changes the player's skin. Only the new skin's images are loaded, as they are needed. */
  @Override
  public void setSkin(Skin skin) {
    if (this.skin != skin) {
      this.skin = skin;
      loadTexture();
    }
  }

  /** Player texture-loading hook. */
  @Override
  public void loadTexture() {
    stateManager.loadTexture(
        skin.getTexturePath(), getWidth(), getHeight()
    );
  }

  @Override
  protected int getBaseDefense() {
    return GameSettings.PLAYER_DEFENSE;
  }

  @Override
  protected int getBaseMagicResist() {
    return GameSettings.PLAYER_MAGIC_RESIST;
  }
}
