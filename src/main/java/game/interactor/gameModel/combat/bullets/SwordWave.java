package game.interactor.gameModel.combat.bullets;

import game.interactor.gameModel.combat.DamageType;
import game.interactor.gameModel.core.Texture;
import game.interactor.gameModel.entityStates.StatusType;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.settings.GameSettings;
import java.awt.geom.Rectangle2D;

/**
 * The wave a charged moonlight sword sends out, as wide as the slash it comes out of: it
 * flies on through everyone it touches, in the air too, hitting each of them once with magic that
 * stuns them and throws them far back. It strikes down the bullets of anyone it may hurt that it
 * sweeps over.
 */
final class SwordWave extends Shot {
    private static final long serialVersionUID = 1L;

    SwordWave(Texture texture, InteractiveEntity owner, double x, double y,
            double directionX, double directionY, double range) {
        super(texture, owner, x, y, directionX, directionY, range, GameSettings.SWORD_WAVE_SPEED);
    }

    @Override
    public BulletType getType() {
        return BulletType.SWORD_WAVE;
    }

    @Override
    public boolean pierces() {
        return true;
    }

    @Override
    protected double getRange() {
        return GameSettings.SWORD_WAVE_RANGE;
    }

    /** Not round: no one is touched by its middle alone, but by any of its width. */
    @Override
    protected double getTouchRadius() {
        return GameSettings.SWORD_WAVE_DEPTH / 2.0;
    }

    /** Touches whom any of its width, across the way it flies, reaches. */
    @Override
    public boolean touches(InteractiveEntity target) {
        Rectangle2D body = target.getSeenBox();
        return reaches(body.getCenterX(), body.getCenterY(),
                Math.max(body.getWidth(), body.getHeight()) / 2);
    }

    @Override
    public boolean strikesDown(Bullet other) {
        return reaches(other.getLocation()[0], other.getLocation()[1],
                Math.max(other.getWidth(), other.getHeight()) / 2.0);
    }

    /**
     * Returns whether any of its width reaches something round a place.
     *
     * @param size how far the thing reaches round its middle, in pixels
     */
    private boolean reaches(double x, double y, double size) {
        double right = x - getLocation()[0];
        double down = y - getLocation()[1];
        double[] heading = getHeading();
        double along = right * heading[0] + down * heading[1];
        double across = -right * heading[1] + down * heading[0];
        return Math.abs(along) <= GameSettings.SWORD_WAVE_DEPTH / 2.0 + size
                && Math.abs(across) <= GameSettings.SWORD_WAVE_WIDTH / 2.0 + size;
    }

    @Override
    protected int getDamage() {
        return GameSettings.SWORD_WAVE_DAMAGE;
    }

    @Override
    protected DamageType getDamageType() {
        return DamageType.MAGIC;
    }

    @Override
    protected double getKnockback() {
        return GameSettings.SWORD_WAVE_KNOCKBACK;
    }

    @Override
    protected StatusType getStatus() {
        return StatusType.STUN;
    }

    @Override
    protected int getStatusTicks() {
        return GameSettings.SWORD_WAVE_STUN_TICKS;
    }
}
