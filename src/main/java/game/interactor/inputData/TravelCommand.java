package game.interactor.inputdata;

/**
 * The local player travels to a lit save point.
 *
 * @param arrivalX where they stand there, across, in world pixels: where they come back to life
 *     at it
 * @param arrivalY where they stand there, up, in world pixels
 */
public record TravelCommand(double arrivalX, double arrivalY) implements CommandType {
}
