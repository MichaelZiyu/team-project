package game.interactor.gamemodel.worldmap;

import game.interactor.gamemodel.entitystates.Direction;

/**
 * A player as a map shows them: an arrow the way they face.
 *
 * @param x the middle of their feet, across, in world pixels
 * @param y the bottom of their feet, up, in world pixels
 * @param facing the way they face
 * @param local whether they play on this computer: then the arrow is white, else blue
 */
public record TravellerMark(double x, double y, Direction facing, boolean local) {
}
