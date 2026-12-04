package game.interactor.interactions;

import game.interactor.gameModel.entityStates.Direction;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;

/**
 * What an entity broadcasts when it attacks the others.
 *
 * @param actor the entity attacking
 * @param direction the way it attacks
 * @param attack how it attacks
 */
public record Interaction(InteractiveEntity actor, Direction direction, Attack attack) {
}
