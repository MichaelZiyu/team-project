package game.interactor.gameModel.bullets;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.Texture;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.settings.GameSettings;

/** The kinds of bullets, for a computer to create the ones others tell it about. */
public enum BulletType {
    ARCANE_PULSE("arcanepulse", GameSettings.ARCANE_PULSE_SIZE,
            GameSettings.ARCANE_PULSE_RADIUS, ArcanePulse::new);

    /** Creates a bullet of one kind. */
    @FunctionalInterface
    private interface Constructor {
        Bullet create(Texture texture, InteractiveEntity owner, double x, double y,
                double directionX, double directionY);
    }

    private final String directory;
    private final int size;
    private final int explosionRadius;
    private final Constructor constructor;

    BulletType(String directory, int size, int explosionRadius, Constructor constructor) {
        this.directory = directory;
        this.size = size;
        this.explosionRadius = explosionRadius;
        this.constructor = constructor;
    }

    public Texture loadTexture(LoadTextureBoundary loader) {
        return loader.loadTexture("textures/bullets/" + directory, size, size);
    }

    /** Loads the animation of its explosion, as big as what the explosion reaches. */
    public Texture loadExplosion(LoadTextureBoundary loader) {
        return loader.loadTexture("textures/bullets/" + directory + "/explosion",
                2 * explosionRadius, 2 * explosionRadius);
    }

    /**
     * Creates a bullet.
     *
     * @param texture its animation, which no one else may be playing
     * @param owner who summons it
     * @param x its middle, in world pixels
     * @param y its middle, in world pixels
     * @param directionX how much of the way it flies is to the right, from -1 to 1
     * @param directionY how much of the way it flies is up, from -1 to 1
     */
    public Bullet create(Texture texture, InteractiveEntity owner, double x, double y,
            double directionX, double directionY) {
        return constructor.create(texture, owner, x, y, directionX, directionY);
    }
}
