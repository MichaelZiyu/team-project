package game.interactor.outputData.commands;

import game.interactor.gameModel.entityStates.StatusType;

/**
 * An entity is put under a status, such as being stunned.
 *
 * @param status the kind of status
 * @param targetId the ID of the entity
 */
public record StatusCommand(StatusType status, String targetId) implements SystemCommand {

    @Override
    public String format() {
        return "status," + status + "," + targetId;
    }

    @Override
    public StatusCommand rename(String from, String to) {
        return targetId.equals(from) ? new StatusCommand(status, to) : this;
    }
}
