package game.interactor.gameModel.systems;

import game.interactor.gameModel.entities.Entity;

/** Entry points for entity interactions in the active world. */
public final class EntitySystem extends InteractiveSystem {
    private EntitySystem() {}

    public enum Action {
        ATTACK
    }

    public static void broadcast(Entity source, Action action) {
    }

    public static void tick() {
    }
}
