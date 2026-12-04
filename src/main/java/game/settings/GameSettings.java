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

    /** How far a player's bare hands reach, in pixels. */
    public static final int PLAYER_ATTACK_RANGE = 52;
    /** How far a player's bare hands knock their targets back, in pixels. */
    public static final double PLAYER_KNOCKBACK = 48;

    /** The size of an item's picture, in pixels. */
    public static final int ITEM_SIZE = 32;

    public static final int SWORD_DAMAGE = PLAYER_ATTACK + 3;
    /** How far a sword reaches, in pixels: a block further than bare hands. */
    public static final int SWORD_RANGE = PLAYER_ATTACK_RANGE + 64;
    public static final double SWORD_KNOCKBACK = 1.5 * PLAYER_KNOCKBACK;

    public static final int HAMMER_DAMAGE = 2;
    public static final double HAMMER_KNOCKBACK = 2 * PLAYER_KNOCKBACK;
    /** How far around where it lands a hammer hits, in pixels: one and a half blocks. */
    public static final int HAMMER_SPLASH_RADIUS = 96;
    /** What a hammer does instead when used in the air, such as while jumping. */
    public static final int HAMMER_JUMP_DAMAGE = 3;
    public static final int HAMMER_JUMP_SPLASH_RADIUS = HAMMER_SPLASH_RADIUS * 3 / 2;

    /** How many ticks a staff has to be charged before it can fire: one and a half seconds. */
    public static final int STAFF_CHARGE_TICKS = 90;
    /** How far away a staff being charged locks onto an enemy, in pixels: 8 blocks. */
    public static final int STAFF_LOCK_RANGE = 8 * 64;
    /** How far a charged staff reaches, in pixels. */
    public static final int CHARGED_STAFF_RANGE = PLAYER_ATTACK_RANGE + 64;
    public static final int ARCANE_PULSE_DAMAGE = 7;
    /** How far the explosion of the staff's bullet knocks everyone in it away, in pixels. */
    public static final double ARCANE_PULSE_KNOCKBACK = 230;
    /** How far around it the staff's bullet explodes, in pixels: 2 blocks. */
    public static final int ARCANE_PULSE_RADIUS = 2 * 64;
    /** How fast the staff's bullet flies, in pixels per tick: faster than anyone runs. */
    public static final double ARCANE_PULSE_SPEED = 12;
    /** How far from its owner the staff's bullet vanishes, in pixels: 10 blocks. */
    public static final int ARCANE_PULSE_RANGE = 10 * 64;
    /** The size of the staff's bullet's picture, in pixels. */
    public static final int ARCANE_PULSE_SIZE = 48;
    /** How far from its middle the staff's bullet touches someone: as far as its rings are seen. */
    public static final int ARCANE_PULSE_TOUCH_RADIUS = 22;

    /** How much experience makes a player's next level. */
    public static final int MAX_EXP = 20;
    /**
     * How many ticks a player who gains a level cannot be hurt: three seconds, well beyond the
     * animation that holds them still meanwhile.
     */
    public static final int INVINCIBLE_TICKS = 180;

    public static final int POTION_HEALING = 8;
    public static final int STARTING_POTIONS = 5;

    /** How many ticks a newly raised shield turns attacks back. */
    public static final int PARRY_TICKS = 15;
    /** How many ticks a shield can be held up after that: one second. */
    public static final int SHIELD_TICKS = 120;
    /** How much of the damage gets through a shield: 40% does not. */
    public static final double SHIELD_DAMAGE_SHARE = 0.6;
    /** How many ticks a lowered shield cannot be raised again: one and a half seconds. */
    public static final int SHIELD_COOLDOWN = 90;
    /** How many ticks someone whose attack was turned back is stunned. */
    public static final int STUN_TICKS = 90;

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
    /** How many ticks apart the attempts to generate mobs are: 3 seconds. */
    public static final int MOB_SPAWN_INTERVAL = 180;
    /** How likely an attempt generates mobs while there are none around, from 0 to 1. */
    public static final double MOB_SPAWN_CHANCE = 1;
    /** The fewest and most mobs generated at once. */
    public static final int MOB_SPAWN_MIN_GROUP = 3;
    public static final int MOB_SPAWN_MAX_GROUP = 5;
    /** How often each kind of mob is generated, compared to the others: any numbers will do. */
    public static final double ZOMBIE_SPAWN_SHARE = 6;
    public static final double CREEPER_SPAWN_SHARE = 4;

    /**
     * How many ticks a mob with nothing to do walks for, then rests for, on average: between half
     * and one and a half times that.
     */
    public static final int MOB_WALK_TICKS = 80;
    public static final int MOB_REST_TICKS = 140;

    public static final int ZOMBIE_HP = 5;
    public static final int ZOMBIE_ATTACK = 1;
    /** How fast a zombie walks, in pixels per tick. */
    public static final double ZOMBIE_WALKING_SPEED = 1.5;
    /** Zombies do not run. */
    public static final double ZOMBIE_RUN_COEFFICIENT = 1;
    public static final int ZOMBIE_WIDTH = 45;
    public static final int ZOMBIE_HEIGHT = 64;
    /** How far away a zombie notices the player, in pixels: 7 blocks. */
    public static final int ZOMBIE_SIGHT_RANGE = 7 * 64;
    /** How far a zombie's attack reaches, in pixels: one block. */
    public static final int ZOMBIE_ATTACK_RANGE = 64;
    /** Zombies do not knock anyone back. */
    public static final double ZOMBIE_KNOCKBACK = 0;
    /** How many ticks a zombie waits between attacks: one second. */
    public static final int ZOMBIE_ATTACK_COOLDOWN = 60;

    public static final int CREEPER_HP = 7;
    public static final double CREEPER_WALKING_SPEED = PLAYER_WALKING_SPEED;
    /** Running makes a creeper faster by half as much as it does a player. */
    public static final double CREEPER_RUN_COEFFICIENT = 1.6;
    /** How far away a creeper notices the player, in pixels: 5 blocks. */
    public static final int CREEPER_SIGHT_RANGE = 5 * 64;
    /** How close to the player a creeper starts to stroll around them, in pixels: 4 blocks. */
    public static final int CREEPER_STROLL_RANGE = 4 * 64;
    /** How close a creeper that only follows the player comes, in pixels. */
    public static final int CREEPER_FOLLOW_DISTANCE = 96;
    /** How many ticks a creeper strolls for: 2 seconds. */
    public static final int CREEPER_STROLL_TICKS = 120;
    /** How many ticks a strolling creeper goes one way for. */
    public static final int CREEPER_TURN_TICKS = 40;
    /** How many ticks a creeper waits before it strolls again: 5 seconds. */
    public static final int CREEPER_COOLDOWN = 300;
    /** How many ticks after it starts running a creeper explodes: 1.3 seconds. */
    public static final int CREEPER_FUSE_TICKS = 78;
    public static final int CREEPER_DAMAGE = 18;
    public static final double CREEPER_KNOCKBACK = 3 * PLAYER_KNOCKBACK;
    /** How far apart an explosion gets weaker, in pixels (0.3 blocks), and by how much. */
    public static final double CREEPER_DECAY_DISTANCE = 0.3 * 64;
    public static final int CREEPER_DAMAGE_DECAY = 5;
    public static final double CREEPER_KNOCKBACK_DECAY = 0.8 * PLAYER_KNOCKBACK;

    /** How far away sounds can be heard, getting quieter on the way, in pixels: 12 blocks. */
    public static final double HEARING_DISTANCE = 12 * 64;
    /** How many ticks apart the steps of someone walking, or running, are. */
    public static final int STEP_TICKS = 20;
    public static final int RUNNING_STEP_TICKS = 13;
    /** How many ticks apart a zombie's groans are, on average: 8 seconds. */
    public static final int ZOMBIE_GROAN_TICKS = 480;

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
