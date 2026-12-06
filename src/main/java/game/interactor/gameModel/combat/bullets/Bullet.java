package game.interactor.gameModel.combat.bullets;

import game.interactor.gameModel.core.Sound;
import game.interactor.gameModel.core.Texture;
import game.interactor.gameModel.core.PhysicsBody;
import game.interactor.gameModel.systems.systemBoundaries.Damageable;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.interactor.outputData.commands.HitCommand;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.IdentityHashMap;
import java.util.Collections;

/**
 * Something an entity summons, which flies on and explodes when it touches someone, or vanishes
 * once it has flown as far as it goes. It flies flat across the picture, whatever is under it:
 * its location is where it is drawn, and it touches whom it is drawn over, wherever they are
 * drawn, on the ground or in the air. Some kinds home in on whom they were aimed at. Its
 * collision box is empty: nothing is pushed by it or stops it.
 */
public abstract class Bullet extends PhysicsBody {
    private static final long serialVersionUID = 1L;

    /** How far apart, in pixels, the places it is checked at along its way in a tick are. */
    private static final double SWEEP_STEP = 8;

    private final transient Texture texture;
    /** How it looks once it comes to rest, if otherwise than flying; or null. */
    private transient Texture restingTexture;
    private transient boolean exploded;

    /** Whom a bullet that pierces has hit already. */
    private final transient Set<InteractiveEntity> struck =
            Collections.newSetFromMap(new IdentityHashMap<>());

    /** Whom it homes in on; null for nobody, so that it flies straight on. */
    private transient InteractiveEntity target;

    /** Where it was a tick ago: it touches whom it went past since, however fast it flies. */
    private double[] from;

    /** How fast it flies, in pixels per tick, across and up the picture. */
    private double velocityX;
    private double velocityY;

    /** How far it has flown, along the way it went, in pixels. */
    private double flown;

    /** How far it flies, in pixels; 0 for as far as its kind does. */
    private final double range;

    /**
     * Creates a bullet.
     *
     * @param texture its animation, which no one else may be playing
     * @param x its middle, as drawn, in world pixels
     * @param y its middle, as drawn, in world pixels
     * @param velocityX how fast it flies to the right, in pixels per tick
     * @param velocityY how fast it flies up, in pixels per tick
     * @param range how far it flies, in pixels, such as to where it was aimed; 0 for as far as its
     *     kind does
     */
    protected Bullet(
            Texture texture, double x, double y,
            double velocityX, double velocityY, double range) {
        this.texture = texture;
        this.range = range;
        this.velocityX = velocityX;
        this.velocityY = velocityY;
        setLocation(x, y);
        setVelocity(new double[]{velocityX, velocityY});
        from = new double[]{x, y};
    }

    /** Returns what kind of bullet it is. */
    public abstract BulletType getType();

    /**
     * Returns whether it flies on through whom it hits, hitting each of them once, rather than
     * exploding on the first.
     */
    public boolean pierces() {
        return false;
    }

    /**
     * Returns those it touches now that it has not hit yet, and remembers them as hit.
     *
     * @param touched everyone it touches now
     */
    public final List<InteractiveEntity> passThrough(List<InteractiveEntity> touched) {
        return touched.stream().filter(struck::add).toList();
    }

    /**
     * Returns whether it sticks in the first it hits, going on as it does then, rather than
     * exploding on them or flying on through them.
     */
    public boolean sticks() {
        return false;
    }

    /**
     * Sticks in someone it hits, if its kind {@link #sticks}. Every computer has it stick.
     *
     * @param owner who summoned it
     * @param target whom it hits
     * @return what hitting them does
     */
    public List<HitCommand> stickInto(InteractiveEntity owner, InteractiveEntity target) {
        throw new UnsupportedOperationException(getType() + " does not stick");
    }

    /**
     * Returns whether it explodes now by itself, touching anyone or not, as one set off to
     * burst a while later does. Most never do.
     */
    public boolean explodesNow() {
        return false;
    }

    /** Returns the sound of it hitting someone: by default, of its exploding. */
    public Sound getHitSound() {
        return getType().getExplosionSound();
    }

    /** Returns how far its kind flies before it vanishes, in pixels. */
    protected abstract double getRange();

    /** Returns how far from its middle it touches someone, in pixels: as far as it is drawn. */
    protected abstract double getTouchRadius();

    /**
     * Returns how fast it turns towards whom it homes in on, in radians per tick; 0 for a kind
     * that flies straight on.
     */
    protected double getTurnRate() {
        return 0;
    }

    /**
     * Returns what its explosion does.
     *
     * @param owner who summoned it
     * @param targets everyone its owner may hurt, wherever they are
     */
    public abstract List<HitCommand> explode(
              InteractiveEntity owner, List<InteractiveEntity> targets);

    /** Stops homing in on whom it does, if they are not among those given, as in a cave. */
    public final void forgetTargetUnlessAmong(Collection<?> present) {
        if (target != null && !present.contains(target)) {
            target = null;
        }
    }

    /** Makes it home in on someone, if its kind does. */
    public void homeIn(InteractiveEntity target) {
        this.target = target;
    }

    /** Returns how far it has flown, along the way it went, in pixels. */
    protected final double getFlown() {
        return flown;
    }

    /**
     * Makes it look otherwise once it comes to rest.
     *
     * @param texture its animation at rest, which no one else may be playing
     */
    public void setRestingTexture(Texture texture) {
        restingTexture = texture;
    }

    /** Returns whether it has come to rest, such as stuck in the ground: then it stays put. */
    protected boolean isResting() {
        return false;
    }

    /**
     * Flies on for a tick. Kinds that fly after who summoned them, as a spear called back does,
     * look where they are.
     *
     * @param owner who summoned it
     */
    public void fly(InteractiveEntity owner) {
        tick();
    }

    @Override
    public void tick() {
        if (isResting()) {
            from = getLocation().clone(); // It went nowhere, and so leaves no trail.
            if (restingTexture != null) {
                restingTexture.tick();
            }
            return;
        }
        steer();
        from = getLocation().clone();
        super.tick();
        flown += Math.hypot(getLocation()[0] - from[0], getLocation()[1] - from[1]);
        texture.tick();
    }

    /** Turns straight towards a place at once, keeping its speed. */
    protected final void turnTowards(Point2D place) {
        double heading =
                Math.atan2(place.getY() - getLocation()[1], place.getX() - getLocation()[0]);
        double speed = Math.hypot(velocityX, velocityY);
        velocityX = Math.cos(heading) * speed;
        velocityY = Math.sin(heading) * speed;
        setVelocity(new double[]{velocityX, velocityY});
    }

    /**
     * Returns whether it keeps homing in on someone; once it does not, it flies straight on.
     * Most kinds home in on them for as long as they are alive.
     */
    protected boolean keepsHomingIn(InteractiveEntity target) {
        return true;
    }

    /** Turns towards whom it homes in on, as fast as its kind turns, while they are alive. */
    private void steer() {
        if (target != null && !keepsHomingIn(target)) {
            target = null;
        }
        if (target == null || getTurnRate() <= 0
                || target instanceof Damageable damageable && !damageable.isAlive()) {
            return;
        }
        Point2D aim = target.getSeenMiddle();
        double wanted = Math.atan2(aim.getY() - getLocation()[1], aim.getX() - getLocation()[0]);
        double heading = Math.atan2(velocityY, velocityX);
        double turn = Math.IEEEremainder(wanted - heading, 2 * Math.PI);
        heading += Math.max(-getTurnRate(), Math.min(getTurnRate(), turn));
        double speed = Math.hypot(velocityX, velocityY);
        velocityX = Math.cos(heading) * speed;
        velocityY = Math.sin(heading) * speed;
        setVelocity(new double[]{velocityX, velocityY});
    }

    /** Returns which way it flies now, for a length of 1. */
    protected final double[] getHeading() {
        double speed = Math.max(Math.hypot(velocityX, velocityY), Double.MIN_NORMAL);
        return new double[]{velocityX / speed, velocityY / speed};
    }

    /** Returns whether it strikes down another bullet as it flies over it. Most do not. */
    public boolean strikesDown(Bullet other) {
        return false;
    }

    /** Returns whether it touches someone, as they are drawn. */
    public boolean touches(InteractiveEntity target) {
        return gapTo(target.getSeenBox()) < getTouchRadius();
    }

    /**
     * Returns how near its middle came to a box, such as where someone's body is drawn, in pixels,
     * along the way it went in the last tick: a fast bullet does not fly past anyone unseen.
     */
    protected final double gapTo(Rectangle2D body) {
        double[] to = getLocation();
        double length = Math.hypot(to[0] - from[0], to[1] - from[1]);
        int steps = Math.max(1, (int) Math.ceil(length / SWEEP_STEP));
        double nearest = Double.MAX_VALUE;
        for (int step = 0; step <= steps; step++) {
            double share = (double) step / steps;
            double x = from[0] + (to[0] - from[0]) * share;
            double y = from[1] + (to[1] - from[1]) * share;
            double across = Math.max(0, Math.max(body.getMinX() - x, x - body.getMaxX()));
            double upDown = Math.max(0, Math.max(body.getMinY() - y, y - body.getMaxY()));
            nearest = Math.min(nearest, Math.hypot(across, upDown));
        }
        return nearest;
    }

    /** Returns where it was a tick ago, in world pixels. */
    public final double[] getLastLocation() {
        return from.clone();
    }

    /** Returns whether it is drawn as it flies. Some kinds are seen only by the trail they leave. */
    public boolean isSeen() {
        return true;
    }

    /** Returns whether it ended back in its owner's hand, as a spear called back does. */
    public boolean isCaught() {
        return false;
    }


    /** Makes it vanish, because it exploded or was struck down. */
    public void end() {
        exploded = true;
    }

    /** Returns whether it has vanished: it exploded, or it has flown as far as it goes. */
    public boolean isOver() {
        return exploded || vanishesAtItsReach() && flown > getReach();
    }

    /** Returns how far it flies, in pixels: as far as it was aimed, or as far as its kind does. */
    protected final double getReach() {
        return range > 0 ? range : getRange();
    }

    /** Returns whether it vanishes once it has flown as far as it goes; otherwise it stays. */
    protected boolean vanishesAtItsReach() {
        return true;
    }

    /** Returns how it looks now: flying, or at rest. */
    public Texture getTexture() {
        return isResting() && restingTexture != null ? restingTexture : texture;
    }

    /** It flies flat across the picture: where it is, is where it is drawn. */
    @Override
    public double getElevation() {
        return 0;
    }

    @Override
    public int getWidth() {
        return 0;
    }

    @Override
    public int getHeight() {
        return 0;
    }
}
