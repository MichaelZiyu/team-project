package game.interactor.outputData.commands;

import game.interactor.gameModel.entityStates.StatusType;

/**
 * An entity is put under a status, such as being stunned.
 *
 * @param status the kind of status
 * @param targetId the ID of the entity
 * @param ticks how long the status lasts
 */
public record StatusCommand(StatusType status, String targetId, int ticks)
        implements SystemCommand {

    /** A status for as long as its kind usually lasts. */
    public StatusCommand(StatusType status, String targetId) {
        this(status, targetId, status.getDefaultTicks());
    }

    @Override
    public String format() {
        return "status," + status + "," + targetId + "," + ticks;
    }

    @Override
    public StatusCommand rename(String from, String to) {
        return targetId.equals(from) ? new StatusCommand(status, to, ticks) : this;
    }
}
