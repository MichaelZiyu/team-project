package game.interactor.gameModel.systems.systemBoundaries;

import game.interactor.gameModel.entityStates.StatusState;

/** Something that can be put under statuses, such as being stunned. */
public interface StatusHolder extends InteractiveEntity {

    /** Puts it under a status, along with those it is under already. */
    void addStatus(StatusState status);
}
