package game.interactor.gameModel.bullets;

import game.interactor.gameModel.Texture;
import game.interactor.gameModel.entities.PhysicsBody;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.interactor.outputData.commands.HitCommand;

import java.awt.geom.Rectangle2D;
import java.util.List;

/**
 * Something an entity summons, which flies straight on and explodes when it touches someone. Its collision box is empty: nothing is pushed by it or stops it.
 */
public abstract class Bullet extends PhysicsBody {
    private static final long serialVersionUID = 1L;

    private final transient Texture texture;
    private final transient InteractiveEntity owner;
    private transient boolean exploded;

    /** How high above the lowest ground it flies, whatever is under it, in pixels. */
    private final double elevation;

    /**
     * Creates a bullet.
     *
     * @param texture its animation, which no one else may be playing
     * @param owner who summons it
     * @param x its middle, in world pixels
     * @param y its middle, in world pixels
     * @param velocityX how fast it flies to the right, in pixels per tick
     * @param velocityY how fast it flies up, in pixels per tick
     */
    protected Bullet(
            Texture texture, InteractiveEntity owner, double x, double y,
            double velocityX, double velocityY) {
        this.texture = texture;
        this.owner = owner;
        this.elevation = owner.getElevation();
        setLocation(x, y);
        setVelocity(new double[]{velocityX, velocityY});
    }

    /** Returns what kind of bullet it is. */
    public abstract BulletType getType();

    /** Returns how far from its owner it vanishes, in pixels. */
    protected abstract double getRange();

    /**
     * Returns what its explosion does.
     *
     * @param targets everyone its owner may hurt, wherever they are
     */
    public abstract List<HitCommand> explode(List<InteractiveEntity> targets);

    @Override
    public void tick() {
        super.tick();
        texture.tick();
    }

    /** Returns whether its picture touches someone. */
    public boolean touches(InteractiveEntity target) {
        Rectangle2D picture = new Rectangle2D.Double(
                getLocation()[0] - texture.getWidth() / 2.0,
                getLocation()[1] - texture.getHeight() / 2.0,
                texture.getWidth(),
                texture.getHeight());
        return picture.intersects(target.getBox());
    }

    /** Makes it vanish, because it exploded. */
    public void end() {
        exploded = true;
    }

    /**
     * Returns whether it has vanished: it exploded, it is too far from its owner, or they left for
     * a cave.
     */
    public boolean isOver() {
        return exploded || !owner.isCollidable() || distanceTo(owner) > getRange();
    }

    public InteractiveEntity getOwner() {
        return owner;
    }

    public Texture getTexture() {
        return texture;
    }

    @Override
    public double getElevation() {
        return elevation;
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
