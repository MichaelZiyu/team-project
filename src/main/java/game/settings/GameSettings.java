package game.settings;

/**
 * Shared mutable game settings. Configure before starting the simulation and renderer.
 */
public class GameSettings {

    /** Target simulation and render rate in frames per second. Must be positive. */
    public static int FPS = 60;

    /** Configured game viewport width in pixels. */
    public static int FRAME_WIDTH = 800;
    /** Configured game viewport height in pixels. */
    public static int FRAME_HEIGHT = 600;

    public static int PLAYER_HP = 20;
    public static int PLAYER_ATTACK = 1;
    /** How fast a player walks, in pixels per tick. */
    public static double PLAYER_WALKING_SPEED = 3;
    /** How many times faster a player runs. */
    public static double PLAYER_RUN_COEFFICIENT = 3;

    /** Default size of a player, as drawn and as collided with, in pixels. */
    public static final int PLAYER_WIDTH = 45;
    public static final int PLAYER_HEIGHT = 64;

    /** How far a player's attack reaches, in pixels: further than a zombie's. */
    public static final int PLAYER_ATTACK_RANGE = 80;
    /** How far a player's attack knocks its targets back, in pixels. */
    public static final double PLAYER_KNOCKBACK = 48;

    /**
     * How fast two bodies are pushed apart when one covers the other
     * completely, in pixels per tick. Faster than anyone runs, so
     * running into someone never carries an entity through them.
     */
    public static final double COLLISION_SPEED = 12;

    /** How far around the player mobs are generated and counted, in pixels: 30 blocks. */
    public static final int SIMULATION_DISTANCE = 30 * 64;
    /** How close to the player mobs may be generated, in pixels: 10 blocks. */
    public static final int MOB_SPAWN_MIN_DISTANCE = 10 * 64;
    /** How many ticks apart the attempts to generate mobs are: 5 seconds. */
    public static final int MOB_SPAWN_INTERVAL = 300;
    /** How likely an attempt generates mobs while there are none around, from 0 to 1. */
    public static final double MOB_SPAWN_CHANCE = 1;
    /** The fewest and most mobs generated at once. */
    public static final int MOB_SPAWN_MIN_GROUP = 3;
    public static final int MOB_SPAWN_MAX_GROUP = 5;

    public static final int ZOMBIE_HP = 5;
    public static final int ZOMBIE_ATTACK = 1;
    /** How fast a zombie walks, in pixels per tick. */
    public static final double ZOMBIE_WALKING_SPEED = 1.5;
    /** Zombies do not run. */
    public static final double ZOMBIE_RUN_COEFFICIENT = 1;
    public static final int ZOMBIE_WIDTH = 45;
    public static final int ZOMBIE_HEIGHT = 64;
    /** How far away a zombie notices the player, in pixels: 20 blocks. */
    public static final int ZOMBIE_SIGHT_RANGE = 20 * 64;
    /** How far a zombie's attack reaches, in pixels: one block. */
    public static final int ZOMBIE_ATTACK_RANGE = 64;
    /** Zombies do not knock anyone back. */
    public static final double ZOMBIE_KNOCKBACK = 0;
    /** How many ticks a zombie waits between attacks: one second. */
    public static final int ZOMBIE_ATTACK_COOLDOWN = 60;

    /** How much faster a body falls each tick, in pixels per tick. */
    public static final double GRAVITY = 0.6;

    /** How high a jump goes: a terrace level and a quarter, in pixels. */
    public static final double JUMP_HEIGHT = 1.25 * 32;

    /**
     * How fast a jump starts rising, in pixels per tick, to peak at {@link #JUMP_HEIGHT}: over one
     * terrace but not two. The half tick of gravity makes up for moving in whole ticks.
     */
    public static final double JUMP_SPEED = Math.sqrt(2 * GRAVITY * JUMP_HEIGHT) + GRAVITY / 2;
}
