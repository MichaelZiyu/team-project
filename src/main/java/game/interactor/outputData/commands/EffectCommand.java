package game.interactor.outputData.commands;

/**
 * An effect is seen at a place, such as a hammer's splash. Whoever made it sees it at once; every
 * other computer is told, and shows it too.
 *
 * @param sourceId the ID of whoever made it
 * @param look the name its animation is registered under, which holds no comma
 * @param x its middle, as drawn in the world, in pixels
 * @param y its middle, as drawn in the world, in pixels
 */
public record EffectCommand(String sourceId, String look, double x, double y)
        implements SystemCommand {

    @Override
    public String format() {
        return "effect," + sourceId + "," + look + "," + x + "," + y;
    }

    @Override
    public EffectCommand rename(String from, String to) {
        return sourceId.equals(from) ? new EffectCommand(to, look, x, y) : this;
    }
}
