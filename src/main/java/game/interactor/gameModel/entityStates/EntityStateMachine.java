package game.interactor.gameModel.entityStates;

import java.util.HashSet;
import java.util.Set;

/** Updates one movement state followed by all active status states. Status order is unspecified. */
public class EntityStateMachine {

    private MovementState movementState;

    private final Set<StatusState> statusStateSet = new HashSet<>();


    /** Advances movement and each status. The movement state must be initialized first. */
    public void tick() {
        movementState.tick();
        for (StatusState state : statusStateSet) {
            state.tick();
        }
    }
}
