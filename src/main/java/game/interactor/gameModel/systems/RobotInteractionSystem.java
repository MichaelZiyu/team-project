package game.interactor.gameModel.systems;

import game.interactor.gameModel.entities.robots.Robot;

import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.interactor.gameModel.systems.systemBoundaries.Team;

import java.util.Collection;
import java.util.Comparator;
import java.util.Optional;

/** Lets the robots this computer decides about act, each on the player nearest to it. */
final class RobotInteractionSystem {

    void tick(Collection<InteractiveEntity> entities) {
        for (InteractiveEntity entity : entities) {
            if (entity instanceof Robot robot && entity.isLocal()) {
                findNearestPlayer(entity, entities).ifPresent(robot::act);
            }
        }
    }

    /** Finds the nearest player, choosing one out of reach only if all of them are. */
    private static Optional<InteractiveEntity> findNearestPlayer(
            InteractiveEntity robot, Collection<InteractiveEntity> entities) {
        return entities.stream()
                .filter(entity -> entity.getTeam() == Team.PLAYERS)
                .min(Comparator.comparing(InteractiveEntity::isCollidable, Comparator.reverseOrder())
                        .thenComparingDouble(robot::distanceTo));
    }
}
