package game.settings;

/**
 * Shared mutable game settings. Configure before starting the simulation and renderer.
 */
public class GameSettings {

    /** Target simulation and render rate in frames per second. Must be positive. */
    public static int FPS = 60;

    /** Multiplier reserved for entity running speed. */
    public static double ENTITY_RUN_COEFFICIENT = 3;
    /** default entity walking speed. */
    public static double ENTITY_WALKING_SPEED = 3;

    /** Configured game viewport width in pixels. */
    public static int FRAME_WIDTH = 800;
    /** Configured game viewport height in pixels. */
    public static int FRAME_HEIGHT = 600;

    public static int PLAYER_HP = 20;
    public static int PLAYER_ATTACK = 1;

    /** Default size of a player, as drawn and as collided with, in pixels. */
    public static final int PLAYER_WIDTH = 45;
    public static final int PLAYER_HEIGHT = 64;

    /** How far an entity's attack reaches, in pixels: one block. */
    public static final int ATTACK_RANGE = 64;

    /**
     * How fast two bodies are pushed apart when one covers the other
     * completely, in pixels per tick. Faster than anyone runs, so
     * running into someone never carries an entity through them.
     */
    public static final double COLLISION_SPEED = 12;
}
