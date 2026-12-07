package game.interactor.gamemodel.worldmap;

/**
 * A save point as a map shows it.
 *
 * @param x the middle of the blocks it covers, across, in world pixels
 * @param y the middle of the blocks it covers, up, in world pixels
 * @param lit whether someone lit it: then it glitters, golden
 */
public record SavePointMark(double x, double y, boolean lit) {
}
