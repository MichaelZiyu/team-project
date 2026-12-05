package game.interactor.interactions;

import game.interactor.gameModel.entityStates.Direction;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.interactor.outputData.commands.HitCommand;

import java.awt.geom.Rectangle2D;
import java.util.List;

/**
 * A beam fired from the middle of the attacker, which is there at once, all along its length:
 * it hits everyone in its way, and knocks them on along it. It aims any way, not only one of the
 * four the attacker can face.
 *
 * @param directionX how much of its way is to the right, for a length of 1
 * @param directionY how much of its way is up, for a length of 1
 * @param length how far it reaches, in pixels
 * @param halfWidth how far from its middle line it hits, in pixels
 * @param damage how much hp it takes away
 * @param knockback how far it knocks its targets along it, in pixels
 */
public record LaserAttack(
        double directionX, double directionY, double length, double halfWidth,
        int damage, double knockback) implements Attack {

    @Override
    public List<HitCommand> hit(
            InteractiveEntity attacker, Direction direction, List<InteractiveEntity> targets) {
        Rectangle2D from = attacker.getBox();
        return targets.stream()
                .filter(target -> isInWay(from.getCenterX(), from.getCenterY(), target))
                .map(target -> new HitCommand(target.getId(), attacker.getId(), damage,
                        directionX * knockback, directionY * knockback, false))
                .toList();
    }

    /** Returns whether a target's box is close enough to the beam from a place. */
    boolean isInWay(double startX, double startY, InteractiveEntity target) {
        Rectangle2D box = target.getBox();
        double toX = box.getCenterX() - startX;
        double toY = box.getCenterY() - startY;
        double along = toX * directionX + toY * directionY;
        // Half the box's smaller side counts as touching the beam.
        double slack = Math.min(box.getWidth(), box.getHeight()) / 2;
        if (along < -slack || along > length + slack) {
            return false;
        }
        double across = Math.abs(toX * directionY - toY * directionX);
        return across <= halfWidth + slack;
    }
}
