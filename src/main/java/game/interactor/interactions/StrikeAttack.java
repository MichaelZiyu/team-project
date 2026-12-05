package game.interactor.interactions;

import game.interactor.gameModel.entityStates.Direction;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.interactor.outputData.commands.HitCommand;

import java.util.Comparator;
import java.util.List;

/**
 * An attack that hits only the nearest of those a sweep would reach.
 *
 * @param sweep how far it reaches, and what it does
 */
public record StrikeAttack(SweepAttack sweep) implements Attack {

    @Override
    public List<HitCommand> hit(
            InteractiveEntity attacker, Direction direction, List<InteractiveEntity> targets) {
        return sweep.hit(attacker, direction, findNearest(attacker, direction, sweep, targets));
    }

    /** Returns the nearest of those a sweep reaches, alone; or nobody. */
    static List<InteractiveEntity> findNearest(InteractiveEntity attacker, Direction direction,
            SweepAttack sweep, List<InteractiveEntity> targets) {
        return targets.stream()
                .filter(target -> sweep.reaches(attacker, direction, target))
                .sorted(Comparator.comparingDouble(attacker::distanceTo))
                .limit(1)
                .toList();
    }
}
