package game.interactor.gameModel.combat.bullets;

import game.interactor.gameModel.combat.DamageType;
import game.interactor.gameModel.core.Texture;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.interactor.outputData.commands.HitCommand;
import game.interactor.gameModel.core.GameSettings;

import java.awt.geom.Point2D;
import java.util.List;

/**
 * The staff's bullet: rings of magic that home in on whom they were aimed at, and explode,
 * knocking everyone around them away. A charged staff summons a stronger burst of them right at
 * whom it strikes.
 */
final class ArcanePulse extends Bullet {
    private static final long serialVersionUID = 1L;

    private final BulletType type;
    private final int damage;

    /** Creates the staff's bullet. */
    static ArcanePulse pulse(Texture texture, double x, double y,
            double directionX, double directionY, double range) {
        return new ArcanePulse(BulletType.ARCANE_PULSE, GameSettings.ARCANE_PULSE_DAMAGE,
                texture, x, y, directionX, directionY, range);
    }

    /** Creates the burst a charged staff strikes with. */
    static ArcanePulse burst(Texture texture, double x, double y,
            double directionX, double directionY, double range) {
        return new ArcanePulse(BulletType.ARCANE_BURST, GameSettings.ARCANE_BURST_DAMAGE,
                texture, x, y, directionX, directionY, range);
    }

    /**
     * Creates the rings.
     *
     * @param type its kind: a pulse, or a burst
     * @param damage how much hp its explosion takes from each it reaches
     */
    private ArcanePulse(BulletType type, int damage, Texture texture,
            double x, double y, double directionX, double directionY, double range) {
        super(texture, x, y,
                directionX * GameSettings.ARCANE_PULSE_SPEED,
                directionY * GameSettings.ARCANE_PULSE_SPEED,
                range);
        this.type = type;
        this.damage = damage;
    }

    @Override
    public BulletType getType() {
        return type;
    }

    @Override
    protected double getRange() {
        return GameSettings.ARCANE_PULSE_RANGE;
    }

    @Override
    protected double getTouchRadius() {
        return GameSettings.ARCANE_PULSE_TOUCH_RADIUS;
    }

    @Override
    protected double getTurnRate() {
        return GameSettings.ARCANE_PULSE_TURN_RATE;
    }

    @Override
    public List<HitCommand> explode(
            InteractiveEntity owner, List<InteractiveEntity> targets) {
        return targets.stream()
                .filter(target -> gapTo(target.getSeenBox()) <= GameSettings.ARCANE_PULSE_RADIUS)
                .map(target -> hit(owner, target))
                .toList();
    }

    /** Hurts someone, and knocks them away from the middle of the explosion. */
    private HitCommand hit(InteractiveEntity owner, InteractiveEntity target) {
        Point2D middle = target.getSeenMiddle();
        double x = middle.getX() - getLocation()[0];
        double y = middle.getY() - getLocation()[1];
        double distance = Math.max(Math.hypot(x, y), Double.MIN_NORMAL);
        return new HitCommand(
                target.getId(),
                owner.getId(),
                damage,
                x / distance * GameSettings.ARCANE_PULSE_KNOCKBACK,
                y / distance * GameSettings.ARCANE_PULSE_KNOCKBACK,
                false).as(DamageType.MAGIC);
    }
}
