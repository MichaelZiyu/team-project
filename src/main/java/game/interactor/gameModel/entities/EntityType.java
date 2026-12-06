package game.interactor.gamemodel.entities;

import game.data.LoadTextureBoundary;
import game.interactor.gamemodel.entities.robots.Bat;
import game.interactor.gamemodel.entities.robots.Creeper;
import game.interactor.gamemodel.entities.robots.FissionBeast;
import game.interactor.gamemodel.entities.robots.Golem;
import game.interactor.gamemodel.entities.robots.LaserSniper;
import game.interactor.gamemodel.entities.robots.Maggot;
import game.interactor.gamemodel.entities.robots.Sandworm;
import game.interactor.gamemodel.entities.robots.ShadowMage;
import game.interactor.gamemodel.entities.robots.Slime;
import game.interactor.gamemodel.entities.robots.SmallSlime;
import game.interactor.gamemodel.entities.robots.Zombie;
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

  /**
   * Creates an entity of this type.
   *
   * @param id its id
   * @param textureLoader loads its images
   * @return the entity
   */
  public Entity create(String id, LoadTextureBoundary textureLoader) {
    return constructor.apply(id, textureLoader);
  }
}
