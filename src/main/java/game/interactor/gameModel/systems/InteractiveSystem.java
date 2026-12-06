package game.interactor.gameModel.systems;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.Effect;
import game.interactor.gameModel.Skin;
import game.interactor.gameModel.core.Sound;
import game.interactor.gameModel.core.Texture;
import game.interactor.gameModel.combat.bullets.Bullet;
import game.interactor.gameModel.systems.inventorysystem.InventorySystem;
import game.interactor.gameModel.systems.systemBoundaries.Collidable;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.interactor.interactions.Interaction;
import game.interactor.outputData.RenderableData.SoundEvent;
import game.interactor.outputData.commands.EffectCommand;
import game.interactor.outputData.commands.SystemCommand;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

/**
 * The system of all interactions happening between different program Entity.
 * The world and its entities use only this class; it
 * hands the work, and the registered entities, to its subsystems.
 *
 * Entities register when they are created and unregister when they
 * die or leave.
 */
public final class InteractiveSystem {

    /** Safe to change during a tick, such as when an entity dies of an attack. */
    private static final Set<InteractiveEntity> ENTITIES = new CopyOnWriteArraySet<>();

    private static final PhysicsSystem PHYSICS = new PhysicsSystem();

    private static final SoundSystem SOUNDS = new SoundSystem(ENTITIES::contains);

    private static final BulletSystem BULLETS = new BulletSystem(SOUNDS, ENTITIES);

    private static final EntityInteractionSystem ENTITY_INTERACTIONS =
            new EntityInteractionSystem(PHYSICS, SOUNDS, BULLETS);

    private static final RobotInteractionSystem ROBOTS = new RobotInteractionSystem();

    /** The effects seen now, such as a hammer's splash. */
    private static final List<Effect> EFFECTS = new ArrayList<>();

    /** The animations of effects every computer is told about, by the names they are told by. */
    private static final Map<String, Texture> LOOKS = new HashMap<>();

    private InteractiveSystem() {
    }

    /** Starts over with no entities, for a new world. */
    public static void reset() {
        ENTITIES.clear();
        ENTITY_INTERACTIONS.clear();
        BULLETS.clear();
        PHYSICS.clear();
        SOUNDS.clear();
        EFFECTS.clear();
    }

    /** Loads the images of every item and bullet. */
    public static void loadTexture(LoadTextureBoundary loader) {
        InventorySystem.loadTexture(loader);
        BULLETS.loadTexture(loader);
    }

    /** Lets an entity interact with others. Registering it again changes nothing. */
    public static void register(InteractiveEntity entity) {
        ENTITIES.add(entity);
    }

    /**
     * Stops an entity interacting with others, as when it dies, leaves, or goes somewhere they are
     * not, such as a cave: nothing reaches it, and nothing it does reaches them.
     */
    public static void unregister(InteractiveEntity entity) {
        ENTITIES.remove(entity);
    }

    /** Returns whether an entity is registered: among the others, interacting with them. */
    public static boolean isPresent(Collidable body) {
        return ENTITIES.contains(body);
    }

    /** Returns those alive an entity may hurt within a distance, in pixels, the nearest first. */
    public static List<InteractiveEntity> findEnemies(InteractiveEntity entity, double distance) {
        return ENTITY_INTERACTIONS.findEnemies(entity, distance, ENTITIES);
    }

    /** Announces an entity's attack on the others, to be settled this tick. */
    public static void broadcast(Interaction interaction) {
        if (!isPresent(interaction.actor())) {
            return; // Somewhere the others are not, it reaches none of them.
        }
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

    /**
     * Registers an effect's animation under a name, so that every computer can be told to show
     * it. Each computer registers the same ones as it loads its items.
     *
     * @param look its name, which holds no comma
     * @param texture its animation; null, as when it could not be loaded, for none
     */
    public static void registerLook(String look, Texture texture) {
        if (texture != null) {
            LOOKS.put(look, texture);
        }
    }

    /**
     * Shows a registered effect here at once, and on every other computer too, unless whoever
     * made it is somewhere nobody else is, such as a cave.
     *
     * @param source who made it
     * @param look the name it is registered under
     * @param x its middle, as drawn in the world, in pixels
     * @param y its middle, as drawn in the world, in pixels
     */
    public static void showEverywhere(InteractiveEntity source, String look, double x, double y) {
        showLook(look, x, y);
        if (isPresent(source)) {
            announce(new EffectCommand(source.getId(), look, x, y));
        }
    }

    /** Shows a registered effect on this computer, if it is registered. */
    static void showLook(String look, double x, double y) {
        Texture texture = LOOKS.get(look);
        if (texture != null) {
            show(new Effect(texture.copy(), x, y));
        }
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
        return BULLETS.getBullets();
    }

    /** Returns the bullets an entity summoned that are still in the air. */
    public static List<Bullet> getBulletsOf(InteractiveEntity owner) {
        return BULLETS.getBulletsOf(owner);
    }

    /** Returns what happened in the last tick, for every computer to be told. */
    public static List<SystemCommand> getCommands() {
        List<SystemCommand> commands = new ArrayList<>(ENTITY_INTERACTIONS.getCommands());
        commands.addAll(BULLETS.getCommands());
        return commands;
    }

    /** Carries out what this computer was told. */
    public static void execute(List<SystemCommand> commands) {
        ENTITY_INTERACTIONS.execute(commands, ENTITIES);
    }

    /** Advances every subsystem by one tick. */
    public static void tick() {
        ROBOTS.tick(ENTITIES);
        ENTITY_INTERACTIONS.tick(ENTITIES);
        BULLETS.tick(ENTITIES);
        PHYSICS.tick(ENTITIES);
        InventorySystem.tick();
        EFFECTS.forEach(Effect::tick);
        EFFECTS.removeIf(Effect::isOver);
        SOUNDS.tick();
    }
}
