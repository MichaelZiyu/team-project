package game.interactor.gameModel.bullets;

import game.interactor.gameModel.Texture;
import game.interactor.gameModel.entityStates.StatusType;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.settings.GameSettings;

/** A rock a golem throws, which stuns whom it hits. */
final class Rock extends Shot {
    private static final long serialVersionUID = 1L;

    Rock(Texture texture, InteractiveEntity owner, double x, double y,
            double directionX, double directionY, double range) {
        super(texture, owner, x, y, directionX, directionY, range, GameSettings.GOLEM_ROCK_SPEED);
    }

    @Override
    public BulletType getType() {
        return BulletType.ROCK;
    }

    @Override
    protected double getRange() {
        return GameSettings.GOLEM_ROCK_RANGE;
    }

    @Override
    protected double getTouchRadius() {
        return GameSettings.GOLEM_ROCK_TOUCH_RADIUS;
    }

    @Override
    protected int getDamage() {
        return GameSettings.GOLEM_ROCK_DAMAGE;
    }

    @Override
    protected double getKnockback() {
        return GameSettings.GOLEM_ROCK_KNOCKBACK;
    }

    @Override
    protected StatusType getStatus() {
        return StatusType.STUN;
    }

    @Override
    protected int getStatusTicks() {
        return GameSettings.GOLEM_ROCK_STATUS_TICKS;
    }
}
