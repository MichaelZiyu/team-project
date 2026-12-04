package game.interactor.outputData.commands;

/**
 * An entity killed another, and is rewarded for it.
 *
 * @param killerId the ID of the entity that killed the other
 * @param exp how much experience it gains
 */
public record KillCommand(String killerId, int exp) implements SystemCommand {

    @Override
    public String format() {
        return "kill," + killerId + "," + exp;
    }

    @Override
    public KillCommand rename(String from, String to) {
        return killerId.equals(from) ? new KillCommand(to, exp) : this;
    }
}
