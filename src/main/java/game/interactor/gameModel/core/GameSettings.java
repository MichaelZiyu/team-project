package game.interactor.gameModel.core;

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

    public static int PLAYER_HP = 40;
    /** How many hp it takes off every physical hit. */
    public static final int PLAYER_DEFENSE = 1;
    /** What percentage of every magic hit it takes off. */
    public static final int PLAYER_MAGIC_RESIST = 0;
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

    /** Bare hands can strike again as soon as a blow is over. */
    public static final int BARE_HANDS_ATTACK_INTERVAL = 0;

    /** The size of an item's picture, in pixels. */
    public static final int ITEM_SIZE = 32;

    /*
     * A weapon's attack interval is how many ticks its user waits after an attack with it is over,
     * its animation played out, before attacking with it again.
     */
    public static final int SWORD_DAMAGE = PLAYER_ATTACK + 5;
    /** How long a sword's user waits after a swing: 7 ticks. */
    public static final int SWORD_ATTACK_INTERVAL = 7;
    /**
     * How far a sword reaches, in pixels, from the middle of its user: a fan in front of them,
     * over two blocks deep.
     */
    public static final int SWORD_RANGE = 150;
    /** How far to each side of the way its user faces a sword's fan reaches, in degrees. */
    public static final double SWORD_SPREAD_DEGREES = 50;
    public static final double SWORD_KNOCKBACK = 1.5 * PLAYER_KNOCKBACK;

    /** A moonlight sword's magic slash: harder than a sword's, and further. */
    public static final int MOONLIGHT_SWORD_DAMAGE = SWORD_DAMAGE + 4;
    public static final int MOONLIGHT_SWORD_RANGE = 200;
    /** A charged moonlight sword's slash, as much further as it is wider. */
    public static final int MOONLIGHT_SWORD_CHARGED_RANGE = 300;
    public static final double MOONLIGHT_SWORD_SPREAD_DEGREES = 60;
    public static final double MOONLIGHT_SWORD_KNOCKBACK = 2 * PLAYER_KNOCKBACK;
    /** How long the key is held to charge a moonlight sword: two and a quarter seconds. */
    public static final int MOONLIGHT_SWORD_CHARGE_TICKS = 135;
    public static final double MOONLIGHT_SWORD_CHARGE_WALKING_SHARE = 0.5;
    /** How long after a slash is over before a moonlight sword can be charged again. */
    public static final int MOONLIGHT_SWORD_ATTACK_INTERVAL = 52;

    /** A fire spear: thrown, it sets whom it hits on fire, and sticks where it comes down. */
    public static final int SPEAR_DAMAGE = 7;
    public static final int SPEAR_BURN_TICKS = 180;
    public static final int SPEAR_RANGE = 14 * 64;
    public static final double SPEAR_SPEED = 80;
    public static final double SPEAR_KNOCKBACK = 24;
    public static final int SPEAR_SIZE = 64;
    /** How big a flying spear's laser, left every tick, is drawn: longer than a tick's flight. */
    public static final int SPEAR_TRAIL_SIZE = 176;
    /** How big the burst of sparks is as a spear called back is caught. */
    public static final int SPEAR_CATCH_SIZE = 192;
    /** How big a spear stuck in the ground is drawn, with its glow, in pixels. */
    public static final int SPEAR_STUCK_SIZE = 128;
    public static final int SPEAR_TOUCH_RADIUS = 14;
    /** How big the burst of flame where a spear hits someone is, from its middle. */
    public static final int SPEAR_HIT_RADIUS = 48;
    /** How near its way a flying spear strikes down an enemy bullet, in pixels. */
    public static final int SPEAR_CUT_RADIUS = 24;
    /** How long the key is held to aim and throw a spear: half a second. */
    public static final int SPEAR_CHARGE_TICKS = 30;
    public static final double SPEAR_CHARGE_WALKING_SHARE = 0.5;
    /** How far away a spear being aimed turns to an enemy by itself. */
    public static final int SPEAR_LOCK_RANGE = 15 * 64;
    /** How long after a spear is back in hand before it can be thrown again: 0.75 seconds. */
    public static final int SPEAR_ATTACK_INTERVAL = 45;
    /** A fire spear called back. */
    public static final int RETURNING_SPEAR_DAMAGE = 5;
    public static final double RETURNING_SPEAR_SPEED = 1.5 * SPEAR_SPEED;
    public static final double RETURNING_SPEAR_TURN_RATE = 0.45;
    public static final int RETURNING_SPEAR_RANGE = 60 * 64;
    public static final int RETURNING_SPEAR_CATCH_DISTANCE = 12;
    /** How near its way a spear called back hits someone, in pixels: a block. */
    public static final int RETURNING_SPEAR_HIT_RADIUS = 64;
    /** How far a spear called back pulls a mob it hits towards its thrower, in pixels. */
    public static final double RETURNING_SPEAR_KNOCKBACK = 500;

    /** A charged moonlight sword's wave. */
    public static final int SWORD_WAVE_DAMAGE = 15;
    public static final int SWORD_WAVE_STUN_TICKS = 180;
    public static final double SWORD_WAVE_KNOCKBACK = 200;
    public static final double SWORD_WAVE_SPEED = 12;
    /** How far it flies before it fades away, in pixels: 15 blocks. */
    public static final int SWORD_WAVE_RANGE = 15 * 64;
    /** How wide it is: as wide as the charged slash it comes out of. */
    public static final int SWORD_WAVE_WIDTH = (int) Math.round(2 * MOONLIGHT_SWORD_CHARGED_RANGE
            * Math.sin(Math.toRadians(MOONLIGHT_SWORD_SPREAD_DEGREES)));
    /** How deep it is, along the way it flies. */
    public static final int SWORD_WAVE_DEPTH = 72;
    /** How big its picture is, square, to hold it flying any of eight ways. */
    public static final int SWORD_WAVE_SIZE = SWORD_WAVE_WIDTH + 24;
    /** How big the flash where it hits someone is, from its middle. */
    public static final int SWORD_WAVE_HIT_RADIUS = 36;

    public static final int HAMMER_DAMAGE = 3;
    /** A hammer can smash again as soon as its smash is over. */
    public static final int HAMMER_ATTACK_INTERVAL = 0;
    public static final double HAMMER_KNOCKBACK = 2 * PLAYER_KNOCKBACK;
    /** How far around where it lands a hammer hits, in pixels: one and a half blocks. */
    public static final int HAMMER_SPLASH_RADIUS = 96;
    /** What a hammer does instead when used in the air, such as while jumping. */
    public static final int HAMMER_JUMP_DAMAGE = 5;
    public static final int HAMMER_JUMP_SPLASH_RADIUS = HAMMER_SPLASH_RADIUS * 3 / 2;
    /**
     * How high over the ground a hammer used in the air throws its user back up, in pixels: five
     * terrace levels and a quarter, so that they can land on ground five levels higher. Once a
     * jump.
     */
    public static final double HAMMER_BOUNCE_HEIGHT = 5.25 * 32;
    /** How long the key is held to charge a hammer in full: three seconds. */
    public static final int HAMMER_CHARGE_TICKS = 3 * FPS;
    public static final double HAMMER_CHARGE_WALKING_SHARE = 0.5;
    /** A charged hammer's smash from the air: three times as hard, stunning whom it hits. */
    public static final int CHARGED_HAMMER_DAMAGE = 3 * HAMMER_JUMP_DAMAGE;
    public static final int CHARGED_HAMMER_STUN_TICKS = 3 * FPS;

    /** An electromagnetic bow, charged for half a second, and its arrow. */
    public static final int ELECTRO_BOW_CHARGE_TICKS = (int) Math.round(0.5 * FPS);
    public static final double ELECTRO_BOW_CHARGE_WALKING_SHARE = 0.5;
    /** How far away a bow being charged turns to an enemy by itself: as far as the others. */
    public static final int ELECTRO_BOW_LOCK_RANGE = 15 * 64;
    /** A bow can be charged again as soon as its shot is over. */
    public static final int ELECTRO_BOW_ATTACK_INTERVAL = 0;
    /** How far a shot kicks its archer back, the other way from it, in pixels. */
    public static final double ELECTRO_BOW_RECOIL = 500;
    /** How high a shot throws its archer up from where they are, in pixels: two blocks. */
    public static final double ELECTRO_BOW_LEAP_HEIGHT = 2 * 64;
    public static final int ELECTRO_ARROW_DAMAGE = 8;
    public static final double ELECTRO_ARROW_KNOCKBACK = 30;
    /** How far an arrow flies before it sticks in the ground, in pixels: twelve blocks. */
    public static final int ELECTRO_ARROW_RANGE = 12 * 64;
    public static final double ELECTRO_ARROW_SPEED = 40;
    public static final int ELECTRO_ARROW_SIZE = 64;
    public static final int ELECTRO_ARROW_TOUCH_RADIUS = 14;
    /** How long after an arrow sticks, in someone or the ground, before it bursts: 0.7 seconds. */
    public static final int ELECTRO_ARROW_FUSE_TICKS = (int) Math.round(0.7 * FPS);
    /** How far around an arrow its blast reaches, in pixels: two blocks. */
    public static final int ELECTRO_BLAST_RADIUS = 2 * 64;
    public static final int ELECTRO_BLAST_DAMAGE = 5;

    /** Staff charge time: 70% of the original 90 ticks, or 1.05 seconds at 60 FPS. */
    public static final int STAFF_CHARGE_TICKS = 63;
    /** A staff can be charged again as soon as its last attack is over. */
    public static final int STAFF_ATTACK_INTERVAL = 0;
    /** How much of their usual speed a player walks at while charging a staff. */
    public static final double STAFF_CHARGE_WALKING_SHARE = 0.5;
    /** How far away a staff being charged locks onto an enemy, in pixels: 15 blocks. */
    public static final int STAFF_LOCK_RANGE = 15 * 64;
    /** How far a charged staff reaches, in pixels. */
    public static final int CHARGED_STAFF_RANGE = PLAYER_ATTACK_RANGE + 64;
    public static final int ARCANE_PULSE_DAMAGE = 7;
    /** How much the burst a charged staff strikes with takes: twice what its bullet does. */
    public static final int ARCANE_BURST_DAMAGE = 2 * ARCANE_PULSE_DAMAGE;
    /** How far the explosion of the staff's bullet knocks everyone in it away, in pixels. */
    public static final double ARCANE_PULSE_KNOCKBACK = 230;
    /** How far around it the staff's bullet explodes, in pixels: 2 blocks. */
    public static final int ARCANE_PULSE_RADIUS = 2 * 64;
    /** How fast the staff's bullet flies, in pixels per tick: faster than anyone runs. */
    public static final double ARCANE_PULSE_SPEED = 12;
    /**
     * How fast the staff's bullet turns towards whom it was aimed at, in radians per tick: it
     * catches up with anyone who walks or runs aside.
     */
    public static final double ARCANE_PULSE_TURN_RATE = 0.1;
    /**
     * How far the staff's bullet flies before it vanishes, in pixels: 16 blocks, a block beyond
     * where the staff locks on, so that it reaches whoever it was aimed at.
     */
    public static final int ARCANE_PULSE_RANGE = STAFF_LOCK_RANGE + 64;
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
    /**
     * How many ticks the invincibility of one charging in the air after a hammer's bounce lasts
     * at a time: renewed while the charge goes on, so it ends soon after.
     */
    public static final int HOVER_INVINCIBLE_TICKS = 6;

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
     * How many ticks a player who parries cannot be hurt, and is purified of harmful statuses:
     * one and a half seconds.
     */
    public static final int PARRY_REWARD_TICKS = 90;
    /** How many ticks a bound entity cannot walk, jump or raise a shield, unless told otherwise. */
    public static final int BIND_TICKS = 180;
    /** How many ticks dark magic drains hp, unless told otherwise: five seconds. */
    public static final int DRAIN_TICKS = 300;
    /** How many ticks dark magic takes to drain one hp: one second. */
    public static final int DRAIN_TICKS_PER_HP = 60;
    /** How long burning lasts unless said otherwise: 3 seconds. */
    public static final int BURN_TICKS = 180;
    /** How many ticks apart a burning entity loses each hp: half a second. */
    public static final int BURN_TICKS_PER_HP = 30;
    /** How much faster a burning entity moves, as a share of its usual speed: half as fast again. */
    public static final double BURN_SPEED_BONUS = 0.5;
    /** How much slower an entity moves in water, as a share of its usual speed. */
    public static final double IN_WATER_SLOWDOWN = 0.3;
    /** About how many ticks a burning entity runs one way before it chooses again. */
    public static final int BURN_CHOOSING_TICKS = 30;
    /** How long being shocked by an electromagnetic blast lasts: five seconds. */
    public static final int SHOCK_TICKS = 5 * FPS;
    /** How much slower a shocked entity moves, as a share of its usual speed. */
    public static final double SHOCK_SLOWDOWN = 0.8;

    /**
     * How fast two bodies are pushed apart when one covers the other
     * completely, in pixels per tick. Faster than anyone runs, so
     * running into someone never carries an entity through them.
     */
    public static final double COLLISION_SPEED = 12;

    /** How far around the player mobs are generated and counted, in pixels: 30 blocks. */
    public static final int SIMULATION_DISTANCE = 30 * 64;
    /**
     * How far from every player a mob is let go of, in pixels: 60 blocks, twice as far as mobs
     * are generated, so that turning back soon finds them still there.
     */
    public static final int MOB_DESPAWN_DISTANCE = 2 * SIMULATION_DISTANCE;
    /** How close to the player mobs may be generated, in pixels: 10 blocks. */
    public static final int MOB_SPAWN_MIN_DISTANCE = 10 * 64;
    /** How many ticks apart the attempts to generate mobs are: 1.5 seconds. */
    public static final int MOB_SPAWN_INTERVAL = 90;
    /** How many mobs around a player, within the simulation distance, stop more being generated. */
    public static final int MOB_CAP = 17;
    /**
     * How likely an attempt generates mobs: this, times the share of the cap still free, and at
     * most certain. Until half the cap is reached, every attempt does.
     */
    public static final double MOB_SPAWN_CHANCE = 2;
    /**
     * How much less likely a kind is chosen for each of its mobs around beyond what its share
     * says, so that one kind does not pile up while others are missing: two too many halve it.
     */
    public static final double MOB_VARIETY = 0.5;
    /**
     * How many of a biome's mobs are of each kind, in percent: in every biome, a zombie's and its
     * three other kinds' add up to 100. Zombies are the most seen, the others fewer each: on the
     * mountains, half are zombies, and golems are rare. Zombies and creepers live in more than
     * one biome, with a share in each.
     * These count mobs, not groups: a kind that comes in threes is chosen a third as often as one
     * that comes alone with the same share, so that as many of each are seen.
     */
    public static final double ZOMBIE_SPAWN_SHARE = 30;
    public static final double MOUNTAINS_ZOMBIE_SPAWN_SHARE = 50;
    public static final double PLAINS_CREEPER_SPAWN_SHARE = 26;
    public static final double MOUNTAINS_CREEPER_SPAWN_SHARE = 23;
    public static final double LASER_SNIPER_SPAWN_SHARE = 28;
    public static final double SLIME_SPAWN_SHARE = 16;
    public static final double FISSION_BEAST_SPAWN_SHARE = 22;
    public static final double BAT_SPAWN_SHARE = 26;
    public static final double SANDWORM_SPAWN_SHARE = 22;
    public static final double GOLEM_SPAWN_SHARE = 15;
    public static final double SHADOW_MAGE_SPAWN_SHARE = 22;
    /** How many zombies, creepers, slimes and bats are generated together, at least and most. */
    public static final int ZOMBIE_MIN_GROUP = 3;
    public static final int ZOMBIE_MAX_GROUP = 5;
    public static final int CREEPER_MIN_GROUP = 1;
    public static final int CREEPER_MAX_GROUP = 3;
    public static final int SLIME_MAX_GROUP = 2;
    public static final int BAT_MIN_GROUP = 1;
    public static final int BAT_MAX_GROUP = 2;

    /**
     * How many ticks a mob with nothing to do walks for, then rests for, on average: between half
     * and one and a half times that.
     */
    public static final int MOB_WALK_TICKS = 80;
    public static final int MOB_REST_TICKS = 140;

    public static final int ZOMBIE_HP = 10;
    /** How many hp it takes off every physical hit. */
    public static final int ZOMBIE_DEFENSE = 1;
    /** What percentage of every magic hit it takes off. */
    public static final int ZOMBIE_MAGIC_RESIST = 0;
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
    /** How many hp it takes off every physical hit. */
    public static final int CREEPER_DEFENSE = 1;
    /** What percentage of every magic hit it takes off. */
    public static final int CREEPER_MAGIC_RESIST = 0;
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

    // A laser sniper: an exiled machine soldier who aims a long rifle from afar.
    public static final int LASER_SNIPER_HP = 10;
    /** How many hp it takes off every physical hit. */
    public static final int LASER_SNIPER_DEFENSE = 1;
    /** What percentage of every magic hit it takes off. */
    public static final int LASER_SNIPER_MAGIC_RESIST = 10;
    /** How much hp her laser takes from everyone in its way. */
    public static final int LASER_SNIPER_ATTACK = 5;
    /** How fast she walks, in pixels per tick: 70% of her original speed of 6. */
    public static final double LASER_SNIPER_WALKING_SPEED = 4.2;
    /** About how many ticks she steps aside one way before she chooses again: half a second. */
    public static final int LASER_SNIPER_DODGE_TICKS = 30;
    /*
     * Sight ranges are set against the screen, about 35 blocks wide and 20 high: a laser sniper
     * sees furthest of all mobs, yet a player near its edge still sees her before she sees them.
     */
    /** How far away she notices a player, and how far her laser reaches, in pixels: 13 blocks. */
    public static final int LASER_SNIPER_SIGHT_RANGE = 13 * 64;
    /** How close she lets a player she sees come before she backs away, in pixels: 7 blocks. */
    public static final int LASER_SNIPER_KEEP_AWAY = 7 * 64;
    /** How far a player she sees may go before she comes nearer, in pixels: 11 blocks. */
    public static final int LASER_SNIPER_KEEP_CLOSE = 11 * 64;
    /** How many ticks she follows her target with her aim: two seconds. */
    public static final int LASER_SNIPER_AIM_TICKS = 120;
    /** How many ticks her aim is fixed before she fires, the line thickened: 0.35 seconds. */
    public static final int LASER_SNIPER_LOCK_TICKS = 21;
    /** How many ticks her beam is seen. */
    public static final int LASER_SNIPER_BEAM_TICKS = 18;
    /** How many ticks she waits after firing: 8.4 seconds. */
    public static final int LASER_SNIPER_COOLDOWN = 402;
    /** How far her laser knocks everyone it hits along it, in pixels. */
    public static final double LASER_SNIPER_KNOCKBACK = 400;
    /** How far from its middle line her laser hits, in pixels. */
    public static final int LASER_SNIPER_BEAM_HALF_WIDTH = 10;
    /** How many times longer harmful statuses last on her: her machine body is fragile. */
    public static final double LASER_SNIPER_STATUS_SENSITIVITY = 2;

    // Slimes hop after a player and hurt whoever they touch; a big one splits into small ones.
    public static final int SLIME_HP = 12;
    /** How many hp it takes off every physical hit. */
    public static final int SLIME_DEFENSE = 1;
    /** What percentage of every magic hit it takes off. */
    public static final int SLIME_MAGIC_RESIST = 15;
    public static final int SMALL_SLIME_HP = 4;
    /** Big or small, a slime hurts this much. */
    public static final int SLIME_ATTACK = 2;
    /** How many ticks a slime waits between attacks: half a zombie's. */
    public static final int SLIME_ATTACK_COOLDOWN = ZOMBIE_ATTACK_COOLDOWN / 2;
    public static final int SLIME_SIGHT_RANGE = CREEPER_SIGHT_RANGE;
    /** How close to a slime someone is hurt by it, in pixels between their boxes. */
    public static final int SLIME_TOUCH_RANGE = 6;
    /** How far one hop takes a slime, in pixels: two and a half blocks, or 1.3 for a small one. */
    public static final double SLIME_HOP_DISTANCE = 2.5 * 64;
    public static final double SMALL_SLIME_HOP_DISTANCE = 1.3 * 64;
    /** How many ticks apart a slime's hops start, its time in the air included: three seconds. */
    public static final int SLIME_HOP_TICKS = 180;
    /** How many small slimes a big one splits into, unless it dies stunned. */
    public static final int SLIME_SPLIT_COUNT = 4;
    public static final int SLIME_WIDTH = 48;
    public static final int SLIME_HEIGHT = 40;
    public static final int SMALL_SLIME_WIDTH = 26;
    public static final int SMALL_SLIME_HEIGHT = 22;

    // A fission beast: a bear eaten by maggots, which tears apart into them when a player comes.
    public static final int FISSION_BEAST_HP = 20;
    /** How many hp it takes off every physical hit. */
    public static final int FISSION_BEAST_DEFENSE = 3;
    /** What percentage of every magic hit it takes off. */
    public static final int FISSION_BEAST_MAGIC_RESIST = 0;
    public static final double FISSION_BEAST_WALKING_SPEED = 1.2;
    /** How far away it notices a player, and tears apart, in pixels: 8 blocks. */
    public static final int FISSION_BEAST_SIGHT_RANGE = 8 * 64;
    /** How many maggots come out of it. */
    public static final int FISSION_BEAST_MAGGOTS = 8;
    public static final int FISSION_BEAST_WIDTH = 80;
    public static final int FISSION_BEAST_HEIGHT = 64;
    /** How far the maggots are thrown out of it, in pixels. */
    public static final double MAGGOT_SCATTER = 90;

    public static final int MAGGOT_HP = 5;
    /** How many hp it takes off every physical hit. */
    public static final int MAGGOT_DEFENSE = 1;
    /** What percentage of every magic hit it takes off. */
    public static final int MAGGOT_MAGIC_RESIST = 0;
    public static final int MAGGOT_ATTACK = 2;
    /** How many ticks a maggot waits between bites: three quarters of a zombie's. */
    public static final int MAGGOT_ATTACK_COOLDOWN = ZOMBIE_ATTACK_COOLDOWN * 3 / 4;
    /** How fast a maggot crawls, in pixels per tick: as fast as a creeper runs. */
    public static final double MAGGOT_WALKING_SPEED = 4.8;
    public static final int MAGGOT_SIGHT_RANGE = 8 * 64;
    public static final int MAGGOT_ATTACK_RANGE = 43;
    public static final int MAGGOT_WIDTH = 28;
    public static final int MAGGOT_HEIGHT = 18;

    // A bat flies out of reach of blows, and spits webs that bind.
    public static final int BAT_HP = 10;
    /** How many hp it takes off every physical hit. */
    public static final int BAT_DEFENSE = 1;
    /** What percentage of every magic hit it takes off. */
    public static final int BAT_MAGIC_RESIST = 10;
    /** How much hp its web takes. */
    public static final int BAT_ATTACK = 4;
    /** How many ticks a bat waits between webs: 8.3 seconds, 1.7 less than ten. */
    public static final int BAT_ATTACK_COOLDOWN = 10 * FPS - (int) Math.round(1.7 * FPS);
    /** How fast it darts to the place it picked, in pixels per tick: 1.6 times a player's sprint. */
    public static final double BAT_DART_SPEED =
            1.6 * PLAYER_WALKING_SPEED * PLAYER_RUN_COEFFICIENT;
    /**
     * How many ticks apart it chooses whether to dart or hang: 20% shorter than half a slime's
     * hops.
     */
    public static final int BAT_DECIDE_TICKS = (int) Math.round(SLIME_HOP_TICKS / 2 * 0.8);
    /** How likely it is to hang where it is, rather than dart, each time it chooses. */
    public static final double BAT_REST_CHANCE = 0.4;
    /** How far from where it is, at least, every place it darts to is, in pixels: 5 blocks. */
    public static final int BAT_MIN_DART = 5 * 64;
    /**
     * How far from where it is, at most, it picks a place to dart to while it sees no player, in
     * pixels: 7 blocks.
     */
    public static final int BAT_ROAM_DISTANCE = 7 * 64;
    /** How far away it notices a player, in pixels: 10 blocks. */
    public static final int BAT_SIGHT_RANGE = 10 * 64;
    /** How close it has to be to spit, in pixels: 7 blocks. */
    public static final int BAT_SHOOT_RANGE = 7 * 64;
    /**
     * How near to and far from a player it sees it darts to, any way round them, in pixels: from 3
     * to 6 blocks, all within its spitting range.
     */
    public static final int BAT_KEEP_NEAR = 3 * 64;
    public static final int BAT_KEEP_FAR = 6 * 64;
    /** How high above the ground it flies, in pixels. */
    public static final double BAT_HOVER_HEIGHT = 56;
    public static final int BAT_WIDTH = 40;
    public static final int BAT_HEIGHT = 30;
    public static final int BAT_WEB_SIZE = 32;
    public static final double BAT_WEB_SPEED = 7;
    public static final int BAT_WEB_RANGE = BAT_SHOOT_RANGE + 64;
    /** How fast its web turns after the player it was spat at, in radians per tick. */
    public static final double BAT_WEB_TURN_RATE = 0.06;
    /** How many ticks its web flies before it vanishes, if it hits no one: three seconds. */
    public static final int BAT_WEB_LIFE_TICKS = 180;
    public static final int BAT_WEB_TOUCH_RADIUS = 12;
    public static final double BAT_WEB_KNOCKBACK = 16;
    /** How many ticks its web binds whom it hits: two seconds at 60 FPS. */
    public static final int BAT_WEB_STATUS_TICKS = 120;

    // A sandworm lies under the ground, breathing above it while no player is near.
    public static final int SANDWORM_HP = 20;
    /** How many hp it takes off every physical hit. */
    public static final int SANDWORM_DEFENSE = 3;
    /** What percentage of every magic hit it takes off. */
    public static final int SANDWORM_MAGIC_RESIST = 10;
    public static final int SANDWORM_ATTACK = 7;
    public static final int SANDWORM_ATTACK_COOLDOWN = ZOMBIE_ATTACK_COOLDOWN;
    public static final double SANDWORM_WALKING_SPEED = 2;
    /**
     * Beyond this, in pixels, it comes up to breathe; within it, it hides: 9 blocks, so that a
     * player sees it breathe well within the screen.
     */
    public static final int SANDWORM_BREATHE_RANGE = 9 * 64;
    /** Within this, in pixels, it comes up and attacks: 6 blocks. */
    public static final int SANDWORM_HUNT_RANGE = 6 * 64;
    public static final int SANDWORM_ATTACK_RANGE = 64;
    public static final int SANDWORM_WIDTH = 48;
    public static final int SANDWORM_HEIGHT = 56;

    // A golem: a mossy stone colossus, slow and heavy, which slams the ground and throws rocks.
    public static final int GOLEM_HP = 30;
    /** How many hp it takes off every physical hit. */
    public static final int GOLEM_DEFENSE = 0;
    /** What percentage of every magic hit it takes off. */
    public static final int GOLEM_MAGIC_RESIST = 10;
    public static final int GOLEM_ATTACK = 15;
    public static final double GOLEM_WALKING_SPEED = 1.3;
    /** How far away it notices a player, and throws rocks at them, in pixels: 10 blocks. */
    public static final int GOLEM_SIGHT_RANGE = 10 * 64;
    /** How close it comes to slam, in pixels. */
    public static final int GOLEM_ATTACK_RANGE = 96;
    /** How many ticks a golem waits between slams: five seconds. */
    public static final int GOLEM_ATTACK_COOLDOWN = 300;
    /** How many ticks it raises its fists before a slam, not moving: 0.75 seconds. */
    public static final int GOLEM_WINDUP_TICKS = 45;
    /** How far ahead its slam lands, and how far around that it hurts everyone, in pixels. */
    public static final int GOLEM_SLAM_REACH = 48;
    public static final int GOLEM_SLAM_RADIUS = 128;
    public static final double GOLEM_SLAM_KNOCKBACK = 120;
    /** How many ticks apart its throws are: twenty seconds. */
    public static final int GOLEM_THROW_COOLDOWN = 1200;
    /** How many times harder than anyone else it is to push or knock back. */
    public static final double GOLEM_HEAVINESS = 8;
    public static final int GOLEM_WIDTH = 72;
    public static final int GOLEM_HEIGHT = 112;
    public static final int GOLEM_ROCK_SIZE = 32;
    public static final int GOLEM_ROCK_DAMAGE = 5;
    public static final double GOLEM_ROCK_SPEED = 8;
    public static final int GOLEM_ROCK_RANGE = GOLEM_SIGHT_RANGE;
    public static final int GOLEM_ROCK_TOUCH_RADIUS = 10;
    public static final double GOLEM_ROCK_KNOCKBACK = 60;
    /** How many ticks its rock stuns whom it hits: a second and two thirds. */
    public static final int GOLEM_ROCK_STATUS_TICKS = 100;

    // A shadow mage casts dark magic from afar, and now and then strikes out of a shadow.
    public static final int SHADOW_MAGE_HP = 14;
    /** How many hp it takes off every physical hit. */
    public static final int SHADOW_MAGE_DEFENSE = 1;
    /** What percentage of every magic hit it takes off. */
    public static final int SHADOW_MAGE_MAGIC_RESIST = 25;
    /** How much hp her dark magic takes, before it drains more. */
    public static final int SHADOW_MAGE_ATTACK = 5;
    public static final double SHADOW_MAGE_WALKING_SPEED = 1.6;
    /** How far away she notices a player, in pixels: 11 blocks. */
    public static final int SHADOW_MAGE_SIGHT_RANGE = 11 * 64;
    /** How close she lets a player come before she backs away, in pixels. */
    public static final int SHADOW_MAGE_KEEP_AWAY = 4 * 64;
    /** How far a player she sees may go before she comes nearer, in pixels: 9 blocks. */
    public static final int SHADOW_MAGE_KEEP_CLOSE = 9 * 64;
    /** How many ticks apart her spells are: 4.2 seconds. */
    public static final int SHADOW_MAGE_ATTACK_COOLDOWN = 252;
    /** How many ticks apart her shadow strikes are: thirty seconds. */
    public static final int SHADOW_MAGE_SKILL_COOLDOWN = 1800;
    /** How many ticks after her shadow appears she goes to it: one and a half seconds. */
    public static final int SHADOW_MAGE_SHADOW_TICKS = 90;
    /** How far from the player her shadow appears, in pixels. */
    public static final int SHADOW_MAGE_SHADOW_DISTANCE = 72;
    /** How many ticks she waits, appeared, before she thrusts. */
    public static final int SHADOW_MAGE_APPEAR_TICKS = 24;
    public static final int SHADOW_MAGE_THRUST_DAMAGE = 15;
    /**
     * How far ahead her thrust reaches beyond her body, and how much wider than her it is on each
     * side, in pixels: two blocks, and nearly half a block.
     */
    public static final int SHADOW_MAGE_THRUST_RANGE = 128;
    public static final int SHADOW_MAGE_THRUST_SPREAD = 28;
    public static final double SHADOW_MAGE_THRUST_KNOCKBACK = 60;
    public static final int DARK_BOLT_SIZE = 32;
    public static final double DARK_BOLT_SPEED = 6;
    public static final int DARK_BOLT_RANGE = SHADOW_MAGE_SIGHT_RANGE + 64;
    public static final int DARK_BOLT_TOUCH_RADIUS = 9;
    public static final double DARK_BOLT_KNOCKBACK = 20;
    /** How many ticks her dark magic drains whom it hits. */
    public static final int DARK_BOLT_STATUS_TICKS = DRAIN_TICKS;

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
