package game.interactor.gamemodel.systems;

import game.interactor.gamemodel.entities.robots.Robot;
import game.interactor.gamemodel.systems.systemboundaries.InteractiveEntity;
import game.interactor.gamemodel.systems.systemboundaries.Team;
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

  /**
   * Finds the nearest player, choosing one who cannot be gone after, such as a dead one, only if
   * none can: then every mob treats them as out of its sight.
   */
  private static Optional<InteractiveEntity> findNearestPlayer(
      InteractiveEntity robot, Collection<InteractiveEntity> entities) {
    return entities.stream()
        .filter(entity -> entity.getTeam() == Team.PLAYERS)
        .min(Comparator.comparing(InteractiveEntity::isTargetable, Comparator.reverseOrder())
            .thenComparingDouble(robot::distanceTo));
  }
}
