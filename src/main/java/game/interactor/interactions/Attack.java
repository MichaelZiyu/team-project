package game.interactor.interactions;

import game.interactor.gameModel.entityStates.Direction;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.interactor.outputData.commands.SystemCommand;

import java.util.List;

/** A way of attacking: whom it hits, and what it does to each of them. */
public interface Attack {

    /**
     * Attacks in a direction.
     *
     * @param attacker who attacks
     * @param direction the way they attack
     * @param targets everyone the attacker may hurt, wherever they are
     * @return what happens to those it hits
     */
    List<? extends SystemCommand> hit(
            InteractiveEntity attacker, Direction direction, List<InteractiveEntity> targets);

    /** Returns whether it can hurt even those on the attacker's own side. */
    default boolean hurtsEveryone() {
        return false;
    }
}
