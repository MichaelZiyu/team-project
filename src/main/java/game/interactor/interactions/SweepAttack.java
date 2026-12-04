package game.interactor.interactions;

import game.interactor.gameModel.entityStates.Direction;
import game.interactor.gameModel.systems.systemBoundaries.Collidable;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.interactor.outputData.commands.HitCommand;

import java.awt.geom.Rectangle2D;
import java.util.List;

/**
 * An attack that hits everyone ahead at once.
 *
 * @param damage how much hp it takes away
 * @param range how far ahead it reaches, in pixels
 * @param knockback how far it knocks its targets back, in pixels
 */
public record SweepAttack(int damage, int range, double knockback) implements Attack {

    @Override
    public List<HitCommand> hit(
            InteractiveEntity attacker, Direction direction, List<InteractiveEntity> targets) {
        return targets.stream()
                .filter(target -> reaches(attacker, direction, range, target))
                .map(target -> new HitCommand(
                        target.getId(),
                        attacker.getId(),
                        damage,
                        direction.x() * knockback,
                        direction.y() * knockback,
                        false))
                .toList();
    }

    /** Returns whether an attack reaching this far ahead, in pixels, gets to a target. */
    static boolean reaches(
            Collidable attacker, Direction direction, int range, Collidable target) {
        Rectangle2D start = attacker.getBox();
        Rectangle2D end = new Rectangle2D.Double(
                start.getX() + direction.x() * range,
                start.getY() + direction.y() * range,
                start.getWidth(),
                start.getHeight());
        return start.createUnion(end).intersects(target.getBox());
    }
}
