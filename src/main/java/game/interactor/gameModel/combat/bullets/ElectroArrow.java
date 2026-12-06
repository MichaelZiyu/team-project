package game.interactor.gameModel.combat.bullets;

import game.interactor.gameModel.core.Sound;
import game.interactor.gameModel.core.Texture;
import game.interactor.gameModel.entityStates.StatusType;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.interactor.outputData.commands.HitCommand;
import game.interactor.gameModel.core.GameSettings;
import java.awt.geom.Point2D;
import java.util.List;

/**
 * The electromagnetic bow's arrow. It flies fast and straight, and sticks in the first one it
 * touches, going about with them, or else in the ground where it comes down. Either way it is set
 * off: a while later it bursts into an electromagnetic blast, which hurts everyone around it and
 * shocks them, slowing them down, without knocking anyone away.
 */
final class ElectroArrow extends Bullet {
    private static final long serialVersionUID = 1L;

    /** How deep in the one it hits it sticks, from where it hit, in pixels. */
    private static final double SINK = 10;

    /** Whether it came down without hitting anyone, and sticks in the ground. */
    private boolean landed;

    /** Whom it sticks in; null if it hit no one. */
    private transient InteractiveEntity stuckIn;

    /** Where it sticks in them, from the middle of their body as it is drawn, in pixels. */
    private double[] offset;

    /** How many ticks until it bursts, once set off; negative before. */
    private int fuse = -1;

    ElectroArrow(Texture texture, double x, double y,
            double directionX, double directionY, double range) {
        super(texture, x, y,
                directionX * GameSettings.ELECTRO_ARROW_SPEED,
                directionY * GameSettings.ELECTRO_ARROW_SPEED,
                range);
    }

    @Override
    public BulletType getType() {
        return BulletType.ELECTRO_ARROW;
    }

    @Override
    public void tick() {
        if (fuse > 0) {
            fuse--;
        }
        if (stuckIn != null) {
            Point2D middle = stuckIn.getSeenMiddle();
            setLocation(middle.getX() + offset[0], middle.getY() + offset[1]);
        }
        boolean flying = !isResting();
        super.tick();
        if (flying && getFlown() >= getReach()) {
            landed = true;
            setVelocity(new double[] {0, 0});
            fuse = GameSettings.ELECTRO_ARROW_FUSE_TICKS;
        }
    }

    /** Stuck in the ground, or in someone, it flies no further. */
    @Override
    protected boolean isResting() {
        return landed || stuckIn != null;
    }

    /** It comes down where it goes, and stays there until it bursts. */
    @Override
    protected boolean vanishesAtItsReach() {
        return false;
    }

    /** Once stuck, it hits no one else. */
    @Override
    public boolean touches(InteractiveEntity target) {
        return !isResting() && super.touches(target);
    }

    @Override
    public boolean sticks() {
        return true;
    }

    /** Sticks in someone, hurting them and knocking them on the way it flew, and is set off. */
    @Override
    public List<HitCommand> stickInto(InteractiveEntity owner, InteractiveEntity target) {
        double[] heading = getHeading();
        Point2D middle = target.getSeenMiddle();
        offset = new double[] {
            Math.max(-SINK, Math.min(SINK, getLocation()[0] - middle.getX())),
            Math.max(-SINK, Math.min(SINK, getLocation()[1] - middle.getY()))};
        stuckIn = target;
        setVelocity(new double[] {0, 0});
        fuse = GameSettings.ELECTRO_ARROW_FUSE_TICKS;
        return List.of(new HitCommand(target.getId(), owner.getId(),
                GameSettings.ELECTRO_ARROW_DAMAGE,
                heading[0] * GameSettings.ELECTRO_ARROW_KNOCKBACK,
                heading[1] * GameSettings.ELECTRO_ARROW_KNOCKBACK,
                false));
    }

    @Override
    public Sound getHitSound() {
        return Sound.ELECTRO_ARROW_HIT;
    }

    /** Set off, it bursts once its fuse is out. */
    @Override
    public boolean explodesNow() {
        return fuse == 0;
    }

    /** Its blast: it hurts and shocks everyone within its radius, knocking no one away. */
    @Override
    public List<HitCommand> explode(
            InteractiveEntity owner, List<InteractiveEntity> targets) {
        return targets.stream()
                .filter(target -> gapTo(target.getSeenBox()) <= GameSettings.ELECTRO_BLAST_RADIUS)
                .map(target -> new HitCommand(target.getId(), owner.getId(),
                        GameSettings.ELECTRO_BLAST_DAMAGE, 0, 0, false,
                        StatusType.SHOCK, GameSettings.SHOCK_TICKS))
                .toList();
    }

    @Override
    protected double getRange() {
        return GameSettings.ELECTRO_ARROW_RANGE;
    }

    @Override
    protected double getTouchRadius() {
        return GameSettings.ELECTRO_ARROW_TOUCH_RADIUS;
    }
}
