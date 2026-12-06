package game.interactor.interactions;

import game.interactor.gameModel.systems.systemBoundaries.Altitude;
import game.interactor.gameModel.combat.bullets.Bullet;
import game.interactor.gameModel.entityStates.Direction;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.interactor.outputData.commands.SystemCommand;

import java.util.List;
import java.util.Map;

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

    /**
     * Attacks in a direction, where bullets fly at the attacker too. Most attacks pass them by.
     *
     * @param attacker who attacks
     * @param direction the way they attack
     * @param targets everyone the attacker may hurt, wherever they are
     * @param bullets the bullets in the air that may hurt the attacker, each with its owner
     * @return what happens to those it hits
     */
    default List<? extends SystemCommand> hit(InteractiveEntity attacker, Direction direction,
            List<InteractiveEntity> targets, Map<Bullet, InteractiveEntity> bullets) {
        return hit(attacker, direction, targets);
    }

    /** Returns whether it can hurt even those on the attacker's own side. */
    default boolean hurtsEveryone() {
        return false;
    }

    /**
     * Returns whether the attack reaches a body at an altitude. A blow from the ground reaches
     * only the ground, so that is the default.
     */
    default boolean reaches(Altitude altitude) {
        return altitude == Altitude.GROUND;
    }
}
