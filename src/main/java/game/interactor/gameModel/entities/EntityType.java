package game.interactor.gameModel.entities;

import game.data.LoadTextureBoundary;

import game.interactor.gameModel.entities.robots.Creeper;
import game.interactor.gameModel.entities.robots.Zombie;
import java.util.function.BiFunction;

/** The kinds of entities, for a computer to create the ones others tell it about. */
public enum EntityType {
    PLAYER(Player::new),
    ZOMBIE(Zombie::new),
    CREEPER(Creeper::new);

    private final BiFunction<String, LoadTextureBoundary, Entity> constructor;

    EntityType(BiFunction<String, LoadTextureBoundary, Entity> constructor) {
        this.constructor = constructor;
    }

    public Entity create(String id, LoadTextureBoundary textureLoader) {
        return constructor.apply(id, textureLoader);
    }
}
