package game.interactor.gamemodel.systems;

import game.data.LoadTextureBoundary;
import game.interactor.gamemodel.Effect;
import game.interactor.gamemodel.Skin;
import game.interactor.gamemodel.Sound;
import game.interactor.gamemodel.bullets.Bullet;
import game.interactor.gamemodel.fixtures.Fixture;
import game.interactor.gamemodel.systems.inventorysystem.InventorySystem;
import game.interactor.gamemodel.systems.systemboundaries.Collidable;
import game.interactor.gamemodel.systems.systemboundaries.FixtureUser;
import game.interactor.gamemodel.systems.systemboundaries.InteractiveEntity;
import game.interactor.interactions.Interaction;
import game.interactor.outputdata.RenderableData.SoundEvent;
import game.interactor.outputdata.commands.SystemCommand;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

/**
 * Runs everything that happens between entities, and between them and
 * the fixtures in the world, in the one world being played. The world,
 * its entities and its fixtures use only this class; it hands the work,
 * and those registered, to its subsystems.
 *
 * <p>Entities register when they are created and unregister when they
 * die or leave; fixtures, when they are put in the world and when they
 * go.
 */
public final class InteractiveSystem {

  /** Safe to change during a tick, such as when an entity dies of an attack. */
  private static final Set<InteractiveEntity> ENTITIES = new CopyOnWriteArraySet<>();

  private static final PhysicsSystem PHYSICS = new PhysicsSystem();

  private static final SoundSystem SOUNDS = new SoundSystem();

  private static final EntityInteractionSystem ENTITY_INTERACTIONS =
      new EntityInteractionSystem(PHYSICS, SOUNDS);

  private static final RobotInteractionSystem ROBOTS = new RobotInteractionSystem();

  private static final FixtureSystem FIXTURES = new FixtureSystem();

  /** The effects seen now, such as a hammer's splash. */
  private static final List<Effect> EFFECTS = new ArrayList<>();

  private InteractiveSystem() {
  }

  /** Starts over with no entities, for a new world. */
  public static void reset() {
    ENTITIES.clear();
    ENTITY_INTERACTIONS.clear();
    PHYSICS.clear();
    SOUNDS.clear();
    EFFECTS.clear();
    FIXTURES.clear();
  }

  /** Loads the images of every item and bullet. */
  public static void loadTexture(LoadTextureBoundary loader) {
    InventorySystem.loadTexture(loader);
    ENTITY_INTERACTIONS.loadTexture(loader);
  }

  /** Lets an entity interact with others. Registering it again changes nothing. */
  public static void register(InteractiveEntity entity) {
    ENTITIES.add(entity);
  }

  /** Lets entities stand on a fixture, or use it. Registering it again changes nothing. */
  public static void register(Fixture fixture) {
    FIXTURES.register(fixture);
  }

  /**
   * Takes an entity out of the system.
   *
   * @param entity the entity
   */
  public static void unregister(InteractiveEntity entity) {
    ENTITIES.remove(entity);
  }

  /** Takes a fixture that went out of the system. */
  public static void unregister(Fixture fixture) {
    FIXTURES.unregister(fixture);
  }

  /** Returns the fixture someone would use if they interacted now, if any. */
  public static Optional<Fixture> findUsable(Collidable user) {
    return FIXTURES.findUsable(user);
  }

  /** Lets someone use the nearest fixture within their reach, if there is one. */
  public static void interact(FixtureUser user) {
    FIXTURES.interact(user);
  }

  /** Returns the fixtures every computer was told to put in the world since this was asked. */
  public static List<Fixture> takePlacedFixtures() {
    return FIXTURES.takePlaced();
  }

  /** Returns those alive an entity may hurt within a distance, in pixels, the nearest first. */
  public static List<InteractiveEntity> findEnemies(InteractiveEntity entity, double distance) {
    return ENTITY_INTERACTIONS.findEnemies(entity, distance, ENTITIES);
  }

  /** Announces an entity's attack on the others, to be settled this tick. */
  public static void broadcast(Interaction interaction) {
    ENTITY_INTERACTIONS.broadcast(interaction);
  }

  /** Announces something already settled, such as a summoned bullet, to every computer. */
  public static void announce(SystemCommand command) {
    ENTITY_INTERACTIONS.announce(command);
  }

  /** Shows an effect until its animation is over, on this computer only. */
  public static void show(Effect effect) {
    EFFECTS.add(effect);
  }

  public static List<Effect> getEffects() {
    return List.copyOf(EFFECTS);
  }

  /**
   * Makes a sound where a body is, on this computer only. Entities make the sounds that every
   * computer has to be told about.
   */
  public static void play(Sound sound, Collidable source) {
    play(sound, Skin.DEFAULT, source);
  }

  /** Makes a sound where a body is, as made with a skin, on this computer only. */
  public static void play(Sound sound, Skin skin, Collidable source) {
    SOUNDS.play(sound, skin, source);
  }

  /** Returns the sounds of the last moment that a listener can hear. */
  public static List<SoundEvent> getSoundEvents(Collidable listener) {
    return SOUNDS.getEvents(listener);
  }

  public static List<Bullet> getBullets() {
    return ENTITY_INTERACTIONS.getBullets();
  }

  /** Returns what happened in the last tick, for every computer to be told. */
  public static List<SystemCommand> getCommands() {
    return ENTITY_INTERACTIONS.getCommands();
  }

  /** Carries out what this computer was told. */
  public static void execute(List<SystemCommand> commands) {
    ENTITY_INTERACTIONS.execute(commands, ENTITIES);
    FIXTURES.execute(commands);
  }

  /** Advances every subsystem by one tick. */
  public static void tick() {
    ROBOTS.tick(ENTITIES);
    ENTITY_INTERACTIONS.tick(ENTITIES);
    FIXTURES.tick(ENTITIES);
    PHYSICS.tick(ENTITIES);
    InventorySystem.tick();
    EFFECTS.forEach(Effect::tick);
    EFFECTS.removeIf(Effect::isOver);
    SOUNDS.tick();
  }
}
