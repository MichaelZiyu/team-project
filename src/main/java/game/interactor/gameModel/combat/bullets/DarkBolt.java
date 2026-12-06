package game.interactor.gameModel.combat.bullets;

import game.interactor.gameModel.combat.DamageType;
import game.interactor.gameModel.core.Texture;
import game.interactor.gameModel.entityStates.StatusType;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.settings.GameSettings;

/** A bolt of a shadow mage's dark magic, which drains the life of whom it hits. */
final class DarkBolt extends Shot {
    private static final long serialVersionUID = 1L;

    DarkBolt(Texture texture, InteractiveEntity owner, double x, double y,
            double directionX, double directionY, double range) {
        super(texture, owner, x, y, directionX, directionY, range, GameSettings.DARK_BOLT_SPEED);
    }

    @Override
    public BulletType getType() {
        return BulletType.DARK_BOLT;
    }

    @Override
    protected double getRange() {
        return GameSettings.DARK_BOLT_RANGE;
    }

    @Override
    protected double getTouchRadius() {
        return GameSettings.DARK_BOLT_TOUCH_RADIUS;
    }

    @Override
    protected int getDamage() {
        return GameSettings.SHADOW_MAGE_ATTACK;
    }

    @Override
    protected double getKnockback() {
        return GameSettings.DARK_BOLT_KNOCKBACK;
    }

    @Override
    protected StatusType getStatus() {
        return StatusType.DRAIN;
    }

    @Override
    protected int getStatusTicks() {
        return GameSettings.DARK_BOLT_STATUS_TICKS;
    }

    /** A dark bolt is magic. */
    @Override
    protected DamageType getDamageType() {
        return DamageType.MAGIC;
    }
}
