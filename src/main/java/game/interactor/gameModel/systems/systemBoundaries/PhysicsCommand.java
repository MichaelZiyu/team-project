package game.interactor.gameModel.systems.systemBoundaries;

/**
 * A force on a body, for the physics system to apply.
 *
 * @param body the body it moves
 * @param repelX how far it knocks the body to the right, in pixels
 * @param repelY how far it knocks the body up, in pixels
 * @param launch whether it also throws the body into the air
 */
public record PhysicsCommand(Collidable body, double repelX, double repelY, boolean launch) {
}
