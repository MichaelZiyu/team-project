package game.interactor.gameModel.entityStates;

/** Movement requests forwarded unchanged to the active behavior. */
public enum MovementCommand {
    START_FORWARD, STOP_FORWARD,
    START_BACKWARD, STOP_BACKWARD,
    START_LEFT, STOP_LEFT,
    START_RIGHT, STOP_RIGHT,
    START_RUNNING, STOP_RUNNING,
    RESET
}
