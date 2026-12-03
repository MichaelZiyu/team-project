package game.interactor.gameModel.entityStates;

import java.io.Serializable;

/** A behavior owns its input policy, animation, and transitions. */
public interface MotionBehavior extends Serializable {
    /** Returns the next behavior when an attack is requested. */
    default MotionBehavior attack(MovementContext movement) {
        return this;
    }

    /** Returns the next behavior. The default policy ignores movement requests. */
    default MotionBehavior handle(MovementCommand command, MovementContext movement) {
        return this;
    }

    /** Allows timed behaviors to complete without a movement command. */
    default MotionBehavior tick(MovementContext movement) {
        return this;
    }

    default boolean isResting() {
        return false;
    }

    EntityStateMachine.Animation getAnimation(MovementContext movement);
}
