package game.interactor.gameModel.systems;

import game.interactor.gameModel.entityStates.Direction;

/**
 * What an entity broadcasts when it attacks.
 *
 * @param attacker the entity attacking
 * @param direction the way it attacks
 * @param range how far the attack reaches, in pixels
 */
public record Attack(InteractiveEntity attacker, Direction direction, int range) {
}
