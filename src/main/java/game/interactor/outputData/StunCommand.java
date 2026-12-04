package game.interactor.outputData;

/**
 * An entity is stunned.
 *
 * @param targetId the ID of the entity
 */
public record StunCommand(String targetId) implements SystemCommand {

    @Override
    public String format() {
        return "stun," + targetId;
    }

    @Override
    public StunCommand rename(String from, String to) {
        return targetId.equals(from) ? new StunCommand(to) : this;
    }
}
