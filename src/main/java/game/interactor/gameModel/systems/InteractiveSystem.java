package game.interactor.gameModel.systems;

import game.interactor.gameModel.entities.Entity;
import java.util.Objects;
import java.util.Set;

/** Shared access to the active world's actual entity collection. */
public abstract class InteractiveSystem {
    protected static Set<Entity> entities = Set.of();

    protected InteractiveSystem() {}

    public static void bindEntities(Set<Entity> worldEntities) {
        entities = Objects.requireNonNull(worldEntities);
    }
}
