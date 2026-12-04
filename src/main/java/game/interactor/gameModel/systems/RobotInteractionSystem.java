package game.interactor.gameModel.systems;

import java.util.Collection;

/** Lets the robots act, and tells them about the player. */
final class RobotInteractionSystem {

    /** This computer's player; null while there is none. */
    private InteractiveEntity player;

    void setPlayer(InteractiveEntity player) {
        this.player = player;
    }

    void tick(Collection<InteractiveEntity> entities) {
        if (player == null) {
            return;
        }
        for (InteractiveEntity entity : entities) {
            if (entity instanceof Robot robot) {
                robot.act(player);
            }
        }
    }
}
