package game.interactor.gameModel.bullets;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.Texture;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.settings.GameSettings;

/** The kinds of bullets, for a computer to create the ones others tell it about. */
public enum BulletType {
    ARCANE_PULSE("arcanepulse", GameSettings.ARCANE_PULSE_SIZE, ArcanePulse::new);

    /** Creates a bullet of one kind. */
    @FunctionalInterface
    private interface Constructor {
        Bullet create(Texture texture, InteractiveEntity owner, double x, double y);
    }

    private final String directory;
    private final int size;
    private final Constructor constructor;

    BulletType(String directory, int size, Constructor constructor) {
        this.directory = directory;
        this.size = size;
        this.constructor = constructor;
    }

    public Texture loadTexture(LoadTextureBoundary loader) {
        return loader.loadTexture("textures/bullets/" + directory, size, size);
    }

    /**
     * Creates a bullet at its owner.
     *
     * @param texture its animation, which no one else may be playing
     * @param owner who summons it
     * @param x how much of the way it flies is to the right, from -1 to 1
     * @param y how much of the way it flies is up, from -1 to 1
     */
    public Bullet create(Texture texture, InteractiveEntity owner, double x, double y) {
        return constructor.create(texture, owner, x, y);
    }
}
