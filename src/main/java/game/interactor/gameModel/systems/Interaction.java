package game.interactor.gameModel.systems;

import game.interactor.gameModel.entityStates.Direction;
import game.interactor.gameModel.systems.EntityInteractionSystem.InteractionAction;

/**
 * What an entity broadcasts when it does something to the others.
 *
 * @param action what it does
 * @param actor the entity doing it
 * @param direction the way it does it
 */
public record Interaction(
        InteractionAction action, InteractiveEntity actor, Direction direction) {
}
