package game.interactor.gameModel.combat.bullets;

import game.interactor.gameModel.core.Texture;
import game.interactor.gameModel.entityStates.StatusType;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.interactor.gameModel.systems.systemBoundaries.Team;
import game.interactor.gameModel.core.GameSettings;
import java.awt.geom.Point2D;

/**
 * A fire spear called back: it flies back into its thrower's hand half as fast again as it was
 * thrown, seen only by the laser it leaves, turning after them, striking down every enemy bullet
 * along its way. It hits everyone within a block of its way, and pulls them hard towards its
 * thrower, players aside.
 */
final class ReturningSpear extends Shot {
    private static final long serialVersionUID = 1L;

    private boolean caught;

    ReturningSpear(Texture texture, double x, double y,
            double directionX, double directionY, double range) {
        super(texture, x, y, directionX, directionY, range,
                GameSettings.RETURNING_SPEAR_SPEED);
    }

    @Override
    public BulletType getType() {
        return BulletType.RETURNING_SPEAR;
    }

    /**
     * Turns after its thrower, and is gone back in their hand: caught as it flies past or into
     * them.
     */
    @Override
    public void fly(InteractiveEntity owner) {
        homeIn(owner);
        Point2D hand = owner.getSeenMiddle();
        if (hand.distance(getLocation()[0], getLocation()[1])
                <= GameSettings.RETURNING_SPEAR_SPEED) {
            turnTowards(hand); // Within a tick's flight: straight into the hand, not past it.
        }
        super.tick();
        if (gapTo(owner.getSeenBox()) < GameSettings.RETURNING_SPEAR_CATCH_DISTANCE) {
            caught = true;
            end();
        }
    }

    /** It pulls whom it hits towards its thrower; a player it only hurts. */
    @Override
    protected double[] knockbackWay(InteractiveEntity owner, InteractiveEntity target) {
        if (target.getTeam() == Team.PLAYERS) {
            return new double[] {0, 0};
        }
        Point2D from = target.getSeenMiddle();
        Point2D to = owner.getSeenMiddle();
        double x = to.getX() - from.getX();
        double y = to.getY() - from.getY();
        double length = Math.max(Math.hypot(x, y), Double.MIN_NORMAL);
        return new double[] {x / length, y / length};
    }

    @Override
    public boolean strikesDown(Bullet other) {
        return gapTo(other.getSeenBox()) <= GameSettings.SPEAR_CUT_RADIUS;
    }

    @Override
    public boolean isSeen() {
        return false;
    }

    @Override
    public boolean isCaught() {
        return caught;
    }

    @Override
    protected double getTurnRate() {
        return GameSettings.RETURNING_SPEAR_TURN_RATE;
    }

    @Override
    public boolean pierces() {
        return true;
    }

    @Override
    protected double getRange() {
        return GameSettings.RETURNING_SPEAR_RANGE;
    }

    @Override
    protected double getTouchRadius() {
        return GameSettings.RETURNING_SPEAR_HIT_RADIUS;
    }

    @Override
    protected int getDamage() {
        return GameSettings.RETURNING_SPEAR_DAMAGE;
    }

    @Override
    protected double getKnockback() {
        return GameSettings.RETURNING_SPEAR_KNOCKBACK;
    }

    @Override
    protected StatusType getStatus() {
        return null;
    }

    @Override
    protected int getStatusTicks() {
        return 0;
    }
}
