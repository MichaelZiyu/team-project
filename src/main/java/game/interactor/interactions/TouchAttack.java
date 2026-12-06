package game.interactor.interactions;

import game.interactor.gamemodel.entitystates.Direction;
import game.interactor.gamemodel.systems.systemboundaries.InteractiveEntity;
import game.interactor.outputdata.commands.HitCommand;
import java.util.List;

/**
 * An attack on everyone touching the attacker, or nearly, on any side, such as a slime's.
 *
 * @param damage how much hp it takes away
 * @param reach how much room may be between the attacker's box and a target's, in pixels
 * @param knockback how far it knocks its targets away, in pixels
 */
public record TouchAttack(int damage, double reach, double knockback) implements Attack {

  @Override
  public List<HitCommand> hit(
      InteractiveEntity attacker, Direction direction, List<InteractiveEntity> targets) {
    return targets.stream()
        .filter(target -> attacker.gapTo(target) <= reach)
        .map(target -> {
          double[] away = attacker.directionTo(target);
          return new HitCommand(target.getId(), attacker.getId(), damage,
              away[0] * knockback, away[1] * knockback, false);
        })
        .toList();
  }
}
