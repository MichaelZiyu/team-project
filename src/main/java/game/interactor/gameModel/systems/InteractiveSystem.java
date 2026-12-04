package game.interactor.gameModel.systems;

import game.interactor.outputData.SystemCommand;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

/**
 * Runs everything that happens between entities, in the one world
 * being played. The world and its entities use only this class; it
 * hands the work, and the registered entities, to its subsystems.
 *
 * Entities register when they are created and unregister when they
 * die or leave.
 */
public final class InteractiveSystem {

    /** Safe to change during a tick, such as when an entity dies of an attack. */
    private static final Set<InteractiveEntity> ENTITIES = new CopyOnWriteArraySet<>();

    private static final EntityInteractionSystem ENTITY_INTERACTIONS =
            new EntityInteractionSystem();

    private static final RobotInteractionSystem ROBOTS = new RobotInteractionSystem();

    private static final PhysicsSystem PHYSICS = new PhysicsSystem();

    private InteractiveSystem() {
    }

    /** Starts over with no entities, for a new world. */
    public static void reset() {
        ENTITIES.clear();
        ENTITY_INTERACTIONS.clear();
        ROBOTS.setPlayer(null);
    }

    /** Tells the robots who this computer's player is. */
    public static void setPlayer(InteractiveEntity player) {
        ROBOTS.setPlayer(player);
    }

    /** Lets an entity interact with others. Registering it again changes nothing. */
    public static void register(InteractiveEntity entity) {
        ENTITIES.add(entity);
    }

    public static void unregister(InteractiveEntity entity) {
        ENTITIES.remove(entity);
    }

    /** Announces what an entity does to the others, to be settled this tick. */
    public static void broadcast(Interaction interaction) {
        ENTITY_INTERACTIONS.broadcast(interaction);
    }

    /** Returns what happened to players in the last tick, for every computer to be told. */
    public static List<SystemCommand> getCommands() {
        return ENTITY_INTERACTIONS.getCommands();
    }

    /** Carries out what this computer was told happened to players. */
    public static void execute(List<SystemCommand> commands) {
        ENTITY_INTERACTIONS.execute(commands, ENTITIES);
    }

    /** Advances every subsystem by one tick. */
    public static void tick() {
        ROBOTS.tick(ENTITIES);
        ENTITY_INTERACTIONS.tick(ENTITIES);
        PHYSICS.tick(ENTITIES);
    }
}
