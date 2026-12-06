package game.interactor.interactions;

import game.interactor.gameModel.combat.DamageType;
import game.interactor.gameModel.entityStates.Direction;
import game.interactor.gameModel.systems.systemBoundaries.Collidable;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.interactor.outputData.commands.HitCommand;

import java.awt.geom.Rectangle2D;
import java.util.List;

/**
 * An attack that hits everyone ahead at once: everyone its attacker's body would touch on its way
 * this far ahead, and as far again to each side as it spreads.
 *
 * @param damage how much hp it takes away
 * @param range how far ahead it reaches, in pixels
 * @param spread how much wider than its attacker it is on each side, in pixels
 * @param knockback how far it knocks its targets back, in pixels
 * @param type what kind of harm it does
 */
public record SweepAttack(int damage, int range, int spread, double knockback, DamageType type)
        implements Attack {

    /** A physical attack. */
    public SweepAttack(int damage, int range, int spread, double knockback) {
        this(damage, range, spread, knockback, DamageType.PHYSICAL);
    }

    /** A physical attack as wide as its attacker. */
    public SweepAttack(int damage, int range, double knockback) {
        this(damage, range, 0, knockback);
    }

    @Override
    public List<HitCommand> hit(
            InteractiveEntity attacker, Direction direction, List<InteractiveEntity> targets) {
        return targets.stream()
                .filter(target -> reaches(attacker, direction, target))
                .map(target -> new HitCommand(
                        target.getId(),
                        attacker.getId(),
                        damage,
                        direction.x() * knockback,
                        direction.y() * knockback,
                        false).as(type))
                .toList();
    }

    /** Returns whether this attack, made one way, gets to a target. */
    boolean reaches(Collidable attacker, Direction direction, Collidable target) {
        return area(attacker, direction).intersects(target.getBox());
    }

    /**
     * Returns where this attack hits, made one way, in world pixels: from the attacker's body to
     * as far ahead as it reaches, widened to each side as it spreads.
     *
     * @param attacker who attacks
     * @param direction which way
     * @return the area it hits
     */
    public Rectangle2D area(Collidable attacker, Direction direction) {
        Rectangle2D start = attacker.getBox();
        Rectangle2D end = new Rectangle2D.Double(
                start.getX() + direction.x() * range,
                start.getY() + direction.y() * range,
                start.getWidth(),
                start.getHeight());
        Rectangle2D swept = start.createUnion(end);
        double sideways = direction.x() == 0 ? spread : 0;
        double upAndDown = direction.y() == 0 ? spread : 0;
        return new Rectangle2D.Double(
                swept.getX() - sideways,
                swept.getY() - upAndDown,
                swept.getWidth() + 2 * sideways,
                swept.getHeight() + 2 * upAndDown);
    }
}
