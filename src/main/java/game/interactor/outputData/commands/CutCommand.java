package game.interactor.outputData.commands;

/**
 * Someone struck down a bullet, which vanishes without exploding.
 *
 * @param ownerId the ID of whoever summoned the bullet
 * @param x where its middle was, as drawn, in world pixels
 * @param y where its middle was, as drawn, in world pixels
 */
public record CutCommand(String ownerId, double x, double y) implements SystemCommand {

    @Override
    public String format() {
        return "cut," + ownerId + "," + x + "," + y;
    }

    @Override
    public CutCommand rename(String from, String to) {
        return ownerId.equals(from) ? new CutCommand(to, x, y) : this;
    }
}
