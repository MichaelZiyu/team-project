package game.interactor.gameModel.systems;

import game.interactor.gameModel.entityStates.Direction;

import java.awt.geom.Rectangle2D;

/**
 * An attack that hits everyone ahead at once.
 *
 * @param damage how much hp it takes away
 * @param range how far ahead it reaches, in pixels
 * @param knockback how far it knocks its targets back, in pixels
 */
public record SweepAttack(int damage, int range, double knockback) implements Attack {

    @Override
    public boolean reaches(Collidable attacker, Direction direction, Collidable target) {
        Rectangle2D start = boxOf(attacker, 0, 0);
        Rectangle2D end = boxOf(attacker, direction.x() * range, direction.y() * range);
        return start.createUnion(end).intersects(boxOf(target, 0, 0));
    }

    /** Returns a body's collision box, moved by a distance. */
    private static Rectangle2D boxOf(Collidable body, double x, double y) {
        double[] feet = body.getLocation();
        return new Rectangle2D.Double(
                feet[0] - body.getWidth() / 2.0 + x,
                feet[1] + y,
                body.getWidth(),
                body.getHeight());
    }
}
