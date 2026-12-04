package game.interactor.gameModel.bullets;

import game.interactor.gameModel.Texture;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.interactor.outputData.commands.HitCommand;
import game.settings.GameSettings;

import java.awt.geom.Rectangle2D;
import java.util.List;

/** The staff's bullet: rings of magic that explode, knocking everyone around them away. */
final class ArcanePulse extends Bullet {
    private static final long serialVersionUID = 1L;

    ArcanePulse(Texture texture, InteractiveEntity owner, double x, double y,
            double directionX, double directionY) {
        super(texture, owner, x, y,
                directionX * GameSettings.ARCANE_PULSE_SPEED,
                directionY * GameSettings.ARCANE_PULSE_SPEED);
    }

    @Override
    public BulletType getType() {
        return BulletType.ARCANE_PULSE;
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
    public List<HitCommand> explode(List<InteractiveEntity> targets) {
        return targets.stream()
                .filter(target -> gapTo(target) <= GameSettings.ARCANE_PULSE_RADIUS)
                .map(this::hit)
                .toList();
    }

    /** Hurts someone, and knocks them away from the middle of the explosion. */
    private HitCommand hit(InteractiveEntity target) {
        Rectangle2D body = target.getBox();
        double x = body.getCenterX() - getLocation()[0];
        double y = body.getCenterY() - getLocation()[1];
        double distance = Math.max(Math.hypot(x, y), Double.MIN_NORMAL);
        return new HitCommand(
                target.getId(),
                getOwner().getId(),
                GameSettings.ARCANE_PULSE_DAMAGE,
                x / distance * GameSettings.ARCANE_PULSE_KNOCKBACK,
                y / distance * GameSettings.ARCANE_PULSE_KNOCKBACK,
                false);
    }
}
