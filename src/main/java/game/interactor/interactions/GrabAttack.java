package game.interactor.interactions;

import game.interactor.gamemodel.entitystates.Direction;
import game.interactor.gamemodel.entitystates.Grab;
import game.interactor.gamemodel.systems.systemboundaries.InteractiveEntity;
import game.interactor.outputdata.commands.GrabCommand;
import java.awt.geom.Rectangle2D;
import java.util.Comparator;
import java.util.List;

/**
 * A grab: it reaches as a sweep ahead would, and takes hold of the nearest one there only. Whose
 * computer decides about them decides whether it holds them, or they parry it.
 *
 * @param grab the kind of grab
 * @param range how far ahead it reaches, in pixels
 */
public record GrabAttack(Grab grab, int range) implements Attack {

  @Override
  public List<GrabCommand> hit(
      InteractiveEntity attacker, Direction direction, List<InteractiveEntity> targets) {
    SweepAttack reach = new SweepAttack(0, range, 0);
    Rectangle2D from = attacker.getBox();
    return targets.stream()
        .filter(target -> reach.reaches(attacker, direction, target))
        .min(Comparator.comparingDouble(target -> Math.hypot(
            target.getBox().getCenterX() - from.getCenterX(),
            target.getBox().getCenterY() - from.getCenterY())))
        .map(target -> new GrabCommand(attacker.getId(), target.getId(), grab,
            GrabCommand.Phase.ATTEMPT))
        .stream()
        .toList();
  }
}
