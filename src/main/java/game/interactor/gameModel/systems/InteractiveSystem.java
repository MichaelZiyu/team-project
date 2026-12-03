package game.interactor.gameModel.systems;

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

    private static final PhysicsSystem PHYSICS = new PhysicsSystem();

    private InteractiveSystem() {
    }

    /** Starts over with no entities, for a new world. */
    public static void reset() {
        ENTITIES.clear();
        ENTITY_INTERACTIONS.clear();
    }

    /** Lets an entity interact with others. Registering it again changes nothing. */
    public static void register(InteractiveEntity entity) {
        ENTITIES.add(entity);
    }

    public static void unregister(InteractiveEntity entity) {
        ENTITIES.remove(entity);
    }

    /** Tells the entity interactions about an attack, to be settled this tick. */
    public static void broadcast(Attack attack) {
        ENTITY_INTERACTIONS.broadcast(attack);
    }

    /** Advances every subsystem by one tick. */
    public static void tick() {
        ENTITY_INTERACTIONS.tick(ENTITIES);
        PHYSICS.tick(ENTITIES);
    }
}
