package game.interactor.interactions;

import game.interactor.gameModel.combat.DamageType;
import game.interactor.gameModel.combat.bullets.Bullet;
import game.interactor.gameModel.entityStates.Direction;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.interactor.outputData.commands.CutCommand;
import game.interactor.outputData.commands.HitCommand;
import game.interactor.outputData.commands.SystemCommand;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A slash through a fan in front of the attacker, any way, such as aslant: it hits only the
 * nearest thing in it, an enemy, or a bullet flying at the attacker, which it strikes down; or,
 * a sweeping one, everything in it.
 *
 * @param damage how much hp it takes away
 * @param range how far it reaches from the middle of the attacker, in pixels
 * @param spreadDegrees how far to each side of the way it is made it reaches, in degrees
 * @param knockback how far it knocks its target back, away from the attacker, in pixels
 * @param wayX how much of the way it is made is to the right, from -1 to 1
 * @param wayY how much of the way it is made is up, from -1 to 1
 * @param type what kind of harm it does
 * @param sweeping whether it hits every enemy in the fan, and strikes down every bullet there,
 *     rather than the nearest one
 */
public record SlashAttack(
        int damage, int range, double spreadDegrees, double knockback, double wayX, double wayY,
        DamageType type, boolean sweeping) implements Attack {

    /** A physical slash that hits the nearest one. */
    public SlashAttack(
            int damage, int range, double spreadDegrees, double knockback,
            double wayX, double wayY) {
        this(damage, range, spreadDegrees, knockback, wayX, wayY, DamageType.PHYSICAL, false);
    }

    @Override
    public List<HitCommand> hit(
            InteractiveEntity attacker, Direction direction, List<InteractiveEntity> targets) {
        if (sweeping) {
            Point2D from = middle(attacker.getBox());
            return targets.stream()
                    .filter(target -> reaches(from, target.getBox()))
                    .map(target -> hit(attacker, target))
                    .toList();
        }
        return nearest(attacker, targets).map(target -> hit(attacker, target)).stream()
                .toList();
    }

    /** It is made its own way, whichever way the attacker faces. */
    @Override
    public List<? extends SystemCommand> hit(InteractiveEntity attacker, Direction direction,
            List<InteractiveEntity> targets, Map<Bullet, InteractiveEntity> bullets) {
        // A bullet flies across the picture, so it is looked for from where the attacker is drawn.
        Point2D seen = middle(attacker.getSeenBox());
        if (sweeping) {
            List<SystemCommand> all = new ArrayList<>(hit(attacker, direction, targets));
            bullets.entrySet().stream()
                    .filter(flying -> reaches(seen, flying.getKey().getBox()))
                    .map(flying -> new CutCommand(flying.getValue().getId(),
                            flying.getKey().getLocation()[0], flying.getKey().getLocation()[1]))
                    .forEach(all::add);
            return all;
        }
        Optional<InteractiveEntity> target = nearest(attacker, targets);
        Optional<Bullet> bullet = bullets.keySet().stream()
                .filter(flying -> reaches(seen, flying.getBox()))
                .min((a, b) -> Double.compare(gap(seen, a.getBox()), gap(seen, b.getBox())));
        if (bullet.isPresent() && (target.isEmpty() || gap(seen, bullet.get().getBox())
                < gap(middle(attacker.getBox()), target.get().getBox()))) {
            double[] at = bullet.get().getLocation();
            return List.of(new CutCommand(bullets.get(bullet.get()).getId(), at[0], at[1]));
        }
        return target.map(found -> hit(attacker, found)).stream().toList();
    }

    /** Returns the nearest of those in the fan, if anyone is. */
    private Optional<InteractiveEntity> nearest(
            InteractiveEntity attacker, List<InteractiveEntity> targets) {
        Point2D from = middle(attacker.getBox());
        return targets.stream()
                .filter(target -> reaches(from, target.getBox()))
                .min((a, b) -> Double.compare(gap(from, a.getBox()), gap(from, b.getBox())));
    }

    /**
     * Returns whether the fan, from a place, reaches a box: some of it is within range, and its
     * middle or its nearest point is within the spread. A box around the place is always reached.
     */
    boolean reaches(Point2D from, Rectangle2D box) {
        Point2D near = nearestPoint(from, box);
        if (near.distance(from) > range) {
            return false;
        }
        return near.distance(from) == 0
                || within(from, middle(box))
                || within(from, near);
    }

    private boolean within(Point2D from, Point2D point) {
        double angle = Math.atan2(point.getY() - from.getY(), point.getX() - from.getX())
                - Math.atan2(wayY, wayX);
        return Math.abs(Math.IEEEremainder(angle, 2 * Math.PI))
                <= Math.toRadians(spreadDegrees);
    }

    /** Hurts a target, and knocks it away from the attacker. */
    private HitCommand hit(InteractiveEntity attacker, InteractiveEntity target) {
        Point2D from = middle(attacker.getBox());
        Point2D to = middle(target.getBox());
        double x = to.getX() - from.getX();
        double y = to.getY() - from.getY();
        double distance = Math.max(Math.hypot(x, y), Double.MIN_NORMAL);
        return new HitCommand(target.getId(), attacker.getId(), damage,
                x / distance * knockback, y / distance * knockback, false).as(type);
    }

    private static double gap(Point2D from, Rectangle2D box) {
        return nearestPoint(from, box).distance(from);
    }

    private static Point2D nearestPoint(Point2D from, Rectangle2D box) {
        return new Point2D.Double(
                Math.max(box.getMinX(), Math.min(box.getMaxX(), from.getX())),
                Math.max(box.getMinY(), Math.min(box.getMaxY(), from.getY())));
    }

    private static Point2D middle(Rectangle2D box) {
        return new Point2D.Double(box.getCenterX(), box.getCenterY());
    }
}
