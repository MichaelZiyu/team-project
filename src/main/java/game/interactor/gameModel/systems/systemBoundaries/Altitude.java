package game.interactor.gameModel.systems.systemBoundaries;

/**
 * How high a body is: in the air, on the ground or under it. Bodies at different altitudes do
 * not bump into each other, and each altitude is reached by different attacks:
 *
 * <ul>
 *   <li>{@link #GROUND}: by every attack.
 *   <li>{@link #AIR}: only by attacks that fly or reach up, such as a staff's arcane pulse, never
 *       by a blow from the ground.
 *   <li>{@link #UNDERGROUND}: by nothing at all.
 * </ul>
 *
 * <p>Jumping lifts a player into the air, so that only bullets hit them; for others it does not
 * change their altitude: a jumping mob is still on the ground's level.
 */
public enum Altitude {
    UNDERGROUND,
    GROUND,
    AIR
}
