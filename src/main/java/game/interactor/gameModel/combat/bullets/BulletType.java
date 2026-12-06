package game.interactor.gameModel.combat.bullets;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.EightWays;
import game.interactor.gameModel.core.Sound;
import game.interactor.gameModel.core.Texture;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.settings.GameSettings;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** The kinds of bullets, for a computer to create the ones others tell it about. */
public enum BulletType {
    ARCANE_PULSE("arcanepulse", GameSettings.ARCANE_PULSE_SIZE,
            GameSettings.ARCANE_PULSE_RADIUS, Sound.BULLET_EXPLODE, ArcanePulse::pulse),
    /** What a charged staff strikes with: the pulse's rings, twice as hard. */
    ARCANE_BURST("arcanepulse", GameSettings.ARCANE_PULSE_SIZE,
            GameSettings.ARCANE_PULSE_RADIUS, Sound.BULLET_EXPLODE, ArcanePulse::burst),
    WEB("web", GameSettings.BAT_WEB_SIZE,
            GameSettings.BAT_WEB_SIZE, Sound.WEB_HIT, Web::new),
    ROCK("rock", GameSettings.GOLEM_ROCK_SIZE,
            GameSettings.GOLEM_ROCK_SIZE, Sound.ROCK_HIT, Rock::new),
    DARK_BOLT("darkbolt", GameSettings.DARK_BOLT_SIZE,
            GameSettings.DARK_BOLT_SIZE, Sound.DARK_BOLT_HIT, DarkBolt::new),
    /** A charged moonlight sword's wave, drawn each of the eight ways it may fly. */
    SWORD_WAVE("swordwave", GameSettings.SWORD_WAVE_SIZE, GameSettings.SWORD_WAVE_HIT_RADIUS,
            Sound.SWORD_WAVE_HIT, SwordWave::new, Look.EIGHT_WAYS),
    /**
     * A fire spear thrown, and one called back: the same spear, drawn each of eight ways where it
     * sticks, and seen in flight by its orange laser. Called back, it bursts into sparks as it is
     * caught.
     */
    SPEAR("spear", GameSettings.SPEAR_SIZE, GameSettings.SPEAR_HIT_RADIUS,
            Sound.BURN, Spear::new, Look.EIGHT_WAYS, Look.TRAIL, Look.STUCK),
    RETURNING_SPEAR("spear", GameSettings.SPEAR_SIZE, GameSettings.SPEAR_HIT_RADIUS,
            Sound.SPEAR_HIT, ReturningSpear::new, Look.EIGHT_WAYS, Look.TRAIL, Look.CATCH),
    /**
     * An electromagnetic arrow: drawn each of eight ways, leaving a trail of light, and
     * crackling once it sticks. Its explosion is its blast.
     */
    ELECTRO_ARROW("electroarrow", GameSettings.ELECTRO_ARROW_SIZE,
            GameSettings.ELECTRO_BLAST_RADIUS, Sound.ELECTRO_BLAST, ElectroArrow::new,
            Look.EIGHT_WAYS, Look.TRAIL, Look.STUCK);

    /** What, besides the bullet and its explosion, a kind of bullet is drawn with. */
    private enum Look {
        /** It is drawn each of the eight ways it may fly, rather than the same any way. */
        EIGHT_WAYS,
        /** It leaves a trail along where it flew each tick, which fades. */
        TRAIL,
        /** It bursts as it is caught back by its owner. */
        CATCH,
        /** It looks otherwise once it comes to rest, such as stuck in the ground. */
        STUCK
    }

    /** Creates a bullet of one kind. */
    @FunctionalInterface
    private interface Constructor {
        Bullet create(Texture texture, InteractiveEntity owner, double x, double y,
                double directionX, double directionY, double range);
    }

    private final String directory;
    private final int size;
    private final int explosionRadius;
    private final Sound explosionSound;
    private final Constructor constructor;

    private final Set<Look> looks;

    BulletType(String directory, int size, int explosionRadius, Sound explosionSound,
            Constructor constructor, Look... looks) {
        this.directory = directory;
        this.size = size;
        this.explosionRadius = explosionRadius;
        this.explosionSound = explosionSound;
        this.constructor = constructor;
        this.looks = looks.length == 0 ? EnumSet.noneOf(Look.class) : EnumSet.copyOf(List.of(looks));
    }

    /**
     * Loads its animations: one, or one for each of the eight ways it may fly, in the order of
     * {@link EightWays#NAMES}.
     */
    public Texture[] loadTextures(LoadTextureBoundary loader) {
        String path = "textures/bullets/" + directory;
        if (!looks.contains(Look.EIGHT_WAYS)) {
            return new Texture[] {loader.loadTexture(path, size, size)};
        }
        return EightWays.NAMES.stream()
                .map(way -> loader.loadTexture(path + "/" + way, size, size))
                .toArray(Texture[]::new);
    }

    /**
     * Returns which of its animations a bullet flying one way shows.
     *
     * @param textures its animations, as {@link #loadTextures} loads them
     * @param directionX how much of the way it flies is to the right
     * @param directionY how much of the way it flies is up
     */
    public Texture pick(Texture[] textures, double directionX, double directionY) {
        return looks.contains(Look.EIGHT_WAYS)
                ? textures[EightWays.nearest(directionX, directionY)] : textures[0];
    }

    /**
     * Loads the trail it leaves, drawn along the picture's width.
     *
     * @return the trail, or null if it leaves none
     */
    public Trail loadTrail(LoadTextureBoundary loader) {
        if (!looks.contains(Look.TRAIL)) {
            return null;
        }
        int trail = GameSettings.SPEAR_TRAIL_SIZE;
        return new Trail(
                loader.loadTexture("textures/bullets/" + directory + "/trail", trail, trail));
    }

    /** Loads its burst as it is caught, or returns null if it is never caught. */
    public Texture loadCatch(LoadTextureBoundary loader) {
        if (!looks.contains(Look.CATCH)) {
            return null;
        }
        int burst = GameSettings.SPEAR_CATCH_SIZE;
        return loader.loadTexture("textures/bullets/" + directory + "/catch", burst, burst);
    }

    /**
     * Loads how it looks once it comes to rest, drawn with the place it rests at in the middle.
     *
     * @return that, or null if it looks the same at rest
     */
    public Texture loadResting(LoadTextureBoundary loader) {
        if (!looks.contains(Look.STUCK)) {
            return null;
        }
        int stuck = GameSettings.SPEAR_STUCK_SIZE;
        return loader.loadTexture("textures/bullets/" + directory + "/stuck", stuck, stuck);
    }

    /** Loads the animation of its explosion, as big as what the explosion reaches. */
    public Texture loadExplosion(LoadTextureBoundary loader) {
        return loader.loadTexture("textures/bullets/" + directory + "/explosion",
                2 * explosionRadius, 2 * explosionRadius);
    }

    /** Returns the sound of it exploding, or hitting someone. */
    public Sound getExplosionSound() {
        return explosionSound;
    }

    /**
     * Creates a bullet.
     *
     * @param texture its animation, which no one else may be playing
     * @param owner who summons it
     * @param x its middle, as drawn, in world pixels
     * @param y its middle, as drawn, in world pixels
     * @param directionX how much of the way it flies is to the right, from -1 to 1
     * @param directionY how much of the way it flies is up, from -1 to 1
     * @param range how far it flies, in pixels; 0 for as far as its kind does
     */
    public Bullet create(Texture texture, InteractiveEntity owner, double x, double y,
            double directionX, double directionY, double range) {
        return constructor.create(texture, owner, x, y, directionX, directionY, range);
    }
}
