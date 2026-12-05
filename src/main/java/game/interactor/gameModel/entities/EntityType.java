package game.interactor.gameModel.entities;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.entities.robots.Bat;
import game.interactor.gameModel.entities.robots.Creeper;
import game.interactor.gameModel.entities.robots.FissionBeast;
import game.interactor.gameModel.entities.robots.Golem;
import game.interactor.gameModel.entities.robots.LaserSniper;
import game.interactor.gameModel.entities.robots.Maggot;
import game.interactor.gameModel.entities.robots.Sandworm;
import game.interactor.gameModel.entities.robots.ShadowMage;
import game.interactor.gameModel.entities.robots.Slime;
import game.interactor.gameModel.entities.robots.SmallSlime;
import game.interactor.gameModel.entities.robots.Zombie;

import java.util.function.BiFunction;

/** The kinds of entities, for a computer to create the ones others tell it about. */
public enum EntityType {
    PLAYER(Player::new),
    ZOMBIE(Zombie::new),
    CREEPER(Creeper::new),
    LASER_SNIPER(LaserSniper::new),
    SLIME(Slime::new),
    SMALL_SLIME(SmallSlime::new),
    FISSION_BEAST(FissionBeast::new),
    MAGGOT(Maggot::new),
    BAT(Bat::new),
    SANDWORM(Sandworm::new),
    GOLEM(Golem::new),
    SHADOW_MAGE(ShadowMage::new);

    private final BiFunction<String, LoadTextureBoundary, Entity> constructor;

    EntityType(BiFunction<String, LoadTextureBoundary, Entity> constructor) {
        this.constructor = constructor;
    }

    public Entity create(String id, LoadTextureBoundary textureLoader) {
        return constructor.apply(id, textureLoader);
    }
}
