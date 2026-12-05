package game.interactor.gameModel.bullets;

import game.interactor.gameModel.Texture;
import game.interactor.gameModel.entityStates.StatusType;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.settings.GameSettings;

/**
 * A sticky web a bat spits, which binds whom it hits. It turns after the player it was spat at
 * until they get out of the bat's reach, and vanishes a while after it was spat if it hits no one.
 */
final class Web extends Shot {
    private static final long serialVersionUID = 1L;

    /** How many ticks it has flown. */
    private int age;

    Web(Texture texture, InteractiveEntity owner, double x, double y,
            double directionX, double directionY, double range) {
        super(texture, owner, x, y, directionX, directionY, range, GameSettings.BAT_WEB_SPEED);
    }

    @Override
    public BulletType getType() {
        return BulletType.WEB;
    }

    @Override
    public void tick() {
        super.tick();
        age++;
    }

    /** It goes on after them while they are as near the bat as it spits. */
    @Override
    protected boolean keepsHomingIn(InteractiveEntity target) {
        double[] bat = getOwner().getLocation();
        double[] them = target.getLocation();
        return Math.hypot(them[0] - bat[0], them[1] - bat[1]) <= GameSettings.BAT_SHOOT_RANGE;
    }

    @Override
    protected double getTurnRate() {
        return GameSettings.BAT_WEB_TURN_RATE;
    }

    /** It flies on past where it was aimed, until its time is up. */
    @Override
    protected boolean vanishesAtItsReach() {
        return false;
    }

    @Override
    public boolean isOver() {
        return super.isOver() || age >= GameSettings.BAT_WEB_LIFE_TICKS;
    }

    @Override
    protected double getRange() {
        return GameSettings.BAT_WEB_RANGE;
    }

    @Override
    protected double getTouchRadius() {
        return GameSettings.BAT_WEB_TOUCH_RADIUS;
    }

    @Override
    protected int getDamage() {
        return GameSettings.BAT_ATTACK;
    }

    @Override
    protected double getKnockback() {
        return GameSettings.BAT_WEB_KNOCKBACK;
    }

    @Override
    protected StatusType getStatus() {
        return StatusType.BIND;
    }

    @Override
    protected int getStatusTicks() {
        return GameSettings.BAT_WEB_STATUS_TICKS;
    }
}
