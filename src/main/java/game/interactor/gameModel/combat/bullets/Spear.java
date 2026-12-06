package game.interactor.gameModel.combat.bullets;

import game.interactor.gameModel.core.Texture;
import game.interactor.gameModel.entityStates.StatusType;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.settings.GameSettings;

/**
 * A fire spear thrown: it flies as fast as a bolt of orange light, seen only by the laser it
 * leaves, straight on through everyone it touches, in the air too, setting each of them on fire
 * and striking down every enemy bullet on its way,
 * and sticks in the ground where it comes down, fifteen blocks away, hurting no one there until its
 * thrower calls it back.
 */
final class Spear extends Shot {
    private static final long serialVersionUID = 1L;

    private boolean stuck;

    Spear(Texture texture, InteractiveEntity owner, double x, double y,
            double directionX, double directionY, double range) {
        super(texture, owner, x, y, directionX, directionY, range, GameSettings.SPEAR_SPEED);
    }

    @Override
    public BulletType getType() {
        return BulletType.SPEAR;
    }

    @Override
    public void tick() {
        boolean flying = !stuck;
        super.tick();
        if (flying && getFlown() >= getReach()) {
            stuck = true;
            setVelocity(new double[] {0, 0});
        }
    }

    /** Stuck in the ground, it stays put, glowing so its thrower sees where. */
    @Override
    protected boolean isResting() {
        return stuck;
    }

    /** Seen as the spear only once it is stuck; flying, only its laser is. */
    @Override
    public boolean isSeen() {
        return stuck;
    }

    @Override
    protected boolean vanishesAtItsReach() {
        return false;
    }

    @Override
    public boolean pierces() {
        return true;
    }

    /** Flying, it strikes down the bullets along its way. */
    @Override
    public boolean strikesDown(Bullet other) {
        return !stuck && gapToSeen(other) <= GameSettings.SPEAR_CUT_RADIUS;
    }

    /** Stuck in the ground, it hurts no one. */
    @Override
    public boolean touches(InteractiveEntity target) {
        return !stuck && super.touches(target);
    }

    @Override
    protected double getRange() {
        return GameSettings.SPEAR_RANGE;
    }

    @Override
    protected double getTouchRadius() {
        return GameSettings.SPEAR_TOUCH_RADIUS;
    }

    @Override
    protected int getDamage() {
        return GameSettings.SPEAR_DAMAGE;
    }

    @Override
    protected double getKnockback() {
        return GameSettings.SPEAR_KNOCKBACK;
    }

    @Override
    protected StatusType getStatus() {
        return StatusType.BURN;
    }

    @Override
    protected int getStatusTicks() {
        return GameSettings.SPEAR_BURN_TICKS;
    }
}
