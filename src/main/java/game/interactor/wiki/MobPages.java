package game.interactor.wiki;

import static game.interactor.wiki.Units.blocks;
import static game.interactor.wiki.Units.blocksPerSecond;
import static game.interactor.wiki.Units.oneDecimal;
import static game.interactor.wiki.Units.seconds;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.core.Texture;
import game.interactor.gameModel.entities.Entity;
import game.interactor.gameModel.entities.EntityType;
import game.interactor.gameModel.entities.robots.Mob;
import game.interactor.wiki.WikiPage.Section;
import game.interactor.wiki.WikiPage.Stat;
import game.interactor.gameModel.core.GameSettings;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * The wiki's pages about mobs, one for each kind, with their figures as the game has them. Each
 * kind's figures are read off a mob of it, made only for that and let go of again; so they are
 * made before the game runs.
 */
public final class MobPages {

    /** How many times bigger than in the world a mob's picture is drawn. */
    private static final int PICTURE_SCALE = 3;

    private final LoadTextureBoundary loader;

    /**
     * Makes the pages from the game's images.
     *
     * @param loader loads the mobs' pictures
     */
    public MobPages(LoadTextureBoundary loader) {
        this.loader = loader;
    }

    /** Makes a page about every kind of mob, in the order the game lists them. */
    public List<WikiPage> pages() {
        return Arrays.stream(EntityType.values())
                .filter(type -> type != EntityType.PLAYER)
                .map(this::page)
                .toList();
    }

    /** Makes a kind of mob's page. */
    WikiPage page(EntityType type) {
        Entity entity = type.create("wiki-" + type, loader);
        entity.stopInteracting(); // It is only looked at.
        Mob mob = (Mob) entity;
        List<Stat> stats = List.of(
                new Stat("Attack", String.valueOf(mob.getStats().getAttack())),
                new Stat("Defense", String.valueOf(mob.getDefense())),
                new Stat("Magic resist", mob.getMagicResist() + "%"),
                new Stat("HP", String.valueOf(mob.getStats().getMaxHp())),
                new Stat("Speed", blocksPerSecond(mob.getAverageSpeed())));
        return new WikiPage(title(type), picture(type, mob), stats, sections(type));
    }

    /** Returns the mob standing still, bigger than in the world. */
    private Texture picture(EntityType type, Mob mob) {
        String folder = "textures/mobs/" + type.name().toLowerCase(Locale.ROOT).replace("_", "");
        if (type == EntityType.CREEPER) {
            folder += "/default"; // It looks like a player, in a skin of theirs.
        }
        return loader.loadTexture(folder + "/rest",
                mob.getWidth() * PICTURE_SCALE, mob.getHeight() * PICTURE_SCALE);
    }

    private static String title(EntityType type) {
        return switch (type) {
            case LASER_SNIPER -> "Laser Sniper";
            case SMALL_SLIME -> "Small Slime";
            case FISSION_BEAST -> "Fission Beast";
            case SHADOW_MAGE -> "Shadow Mage";
            default -> type.name().charAt(0) + type.name().substring(1).toLowerCase(Locale.ROOT);
        };
    }

    private static List<Section> sections(EntityType type) {
        return switch (type) {
            case ZOMBIE -> List.of(
                    new Section("Behavior",
                            "Comes in groups of " + GameSettings.ZOMBIE_MIN_GROUP + " to "
                                    + GameSettings.ZOMBIE_MAX_GROUP + ". It notices you within "
                                    + blocks(GameSettings.ZOMBIE_SIGHT_RANGE)
                                    + " and walks after you, jumping onto terraces in its way."),
                    new Section("Attack",
                            "Hits you from within " + blocks(GameSettings.ZOMBIE_ATTACK_RANGE)
                                    + " for " + GameSettings.ZOMBIE_ATTACK
                                    + " physical damage, once every "
                                    + seconds(GameSettings.ZOMBIE_ATTACK_COOLDOWN) + "."));
            case CREEPER -> List.of(
                    new Section("Behavior",
                            "Looks almost like a player, in one of the players' skins. It "
                                    + "notices you within "
                                    + blocks(GameSettings.CREEPER_SIGHT_RANGE)
                                    + " and follows you. Once within "
                                    + blocks(GameSettings.CREEPER_STROLL_RANGE)
                                    + ", it strolls around you as if it meant no harm for "
                                    + seconds(GameSettings.CREEPER_STROLL_TICKS) + "."),
                    new Section("Explosion",
                            "Then it lights its fuse and runs at you, "
                                    + oneDecimal(GameSettings.CREEPER_RUN_COEFFICIENT)
                                    + " times as fast as it walks, and blows itself up "
                                    + seconds(GameSettings.CREEPER_FUSE_TICKS)
                                    + " later: " + GameSettings.CREEPER_DAMAGE
                                    + " physical damage right next to it, "
                                    + GameSettings.CREEPER_DAMAGE_DECAY + " less for every "
                                    + blocks(GameSettings.CREEPER_DECAY_DISTANCE)
                                    + " further away, and a knockback of "
                                    + blocks(GameSettings.CREEPER_KNOCKBACK)
                                    + ". Run as soon as you hear the fuse."),
                    new Section("Tip",
                            "If you get out of its sight while it strolls, it waits "
                                    + seconds(GameSettings.CREEPER_COOLDOWN)
                                    + " before it strolls again."));
            case LASER_SNIPER -> List.of(
                    new Section("Behavior",
                            "An exiled machine soldier. She sees further than any other mob, "
                                    + blocks(GameSettings.LASER_SNIPER_SIGHT_RANGE)
                                    + ", and keeps you between "
                                    + blocks(GameSettings.LASER_SNIPER_KEEP_AWAY) + " and "
                                    + blocks(GameSettings.LASER_SNIPER_KEEP_CLOSE)
                                    + " away, backing off and stepping aside to dodge."),
                    new Section("Laser",
                            "She aims at you for "
                                    + seconds(GameSettings.LASER_SNIPER_AIM_TICKS)
                                    + ", shown by a thin red line. Then the aim locks, the line "
                                    + "thickening, and "
                                    + seconds(GameSettings.LASER_SNIPER_LOCK_TICKS)
                                    + " later the laser hits everyone along the line, "
                                    + blocks(GameSettings.LASER_SNIPER_SIGHT_RANGE)
                                    + " long: " + GameSettings.LASER_SNIPER_ATTACK
                                    + " physical damage and a knockback of "
                                    + blocks(GameSettings.LASER_SNIPER_KNOCKBACK)
                                    + ". Step off the thick line before she fires. She fires "
                                    + "once every " + seconds(GameSettings.LASER_SNIPER_COOLDOWN)
                                    + "."),
                    new Section("Weakness",
                            "Leaving her sight, or stunning her, while she aims makes her "
                                    + "give up. Her machine body is fragile: harmful statuses "
                                    + "last " + oneDecimal(
                                            GameSettings.LASER_SNIPER_STATUS_SENSITIVITY)
                                    + " times as long on her."));
            case SLIME -> List.of(
                    new Section("Behavior",
                            "Moves only by hopping, " + blocks(GameSettings.SLIME_HOP_DISTANCE)
                                    + " a hop, one hop every "
                                    + seconds(GameSettings.SLIME_HOP_TICKS)
                                    + ", after you once you are within "
                                    + blocks(GameSettings.SLIME_SIGHT_RANGE) + "."),
                    new Section("Attack",
                            "Hurts whoever it touches for " + GameSettings.SLIME_ATTACK
                                    + " physical damage, at most once every "
                                    + seconds(GameSettings.SLIME_ATTACK_COOLDOWN) + "."),
                    new Section("Splitting",
                            "Killed, it splits into " + GameSettings.SLIME_SPLIT_COUNT
                                    + " small slimes, unless it was stunned when it died."));
            case SMALL_SLIME -> List.of(
                    new Section("Behavior",
                            "Comes out of a slime that dies. It hops like one, only "
                                    + blocks(GameSettings.SMALL_SLIME_HOP_DISTANCE)
                                    + " a hop, and hurts whoever it touches for "
                                    + GameSettings.SLIME_ATTACK
                                    + " physical damage. Killing it gives no experience."));
            case FISSION_BEAST -> List.of(
                    new Section("Behavior",
                            "A black bear eaten through by maggots. It never attacks."),
                    new Section("Tearing apart",
                            "Once you come within "
                                    + blocks(GameSettings.FISSION_BEAST_SIGHT_RANGE)
                                    + ", it tears apart down the middle and "
                                    + GameSettings.FISSION_BEAST_MAGGOTS
                                    + " maggots crawl out of it. Nothing stops it once it has "
                                    + "started. Kill it from afar before it sees you."));
            case MAGGOT -> List.of(
                    new Section("Behavior",
                            "Crawls out of a fission beast. Small and quick, it crawls after "
                                    + "you once you are within "
                                    + blocks(GameSettings.MAGGOT_SIGHT_RANGE)
                                    + " and bites from within "
                                    + blocks(GameSettings.MAGGOT_ATTACK_RANGE) + " for "
                                    + GameSettings.MAGGOT_ATTACK + " physical damage, once every "
                                    + seconds(GameSettings.MAGGOT_ATTACK_COOLDOWN) + "."));
            case BAT -> List.of(
                    new Section("Behavior",
                            "Flies " + blocks(GameSettings.BAT_HOVER_HEIGHT)
                                    + " above the ground, out of reach of melee blows: only "
                                    + "bullets, such as the staff's pulse or a fire spear, "
                                    + "reach it. Every " + seconds(GameSettings.BAT_DECIDE_TICKS)
                                    + " it either hangs where it is or darts "
                                    + blocksPerSecond(GameSettings.BAT_DART_SPEED)
                                    + " to a new place " + blocks(GameSettings.BAT_KEEP_NEAR)
                                    + " to " + blocks(GameSettings.BAT_KEEP_FAR)
                                    + " from you, always at least "
                                    + blocks(GameSettings.BAT_MIN_DART)
                                    + " from where it was. Its speed above is its average."),
                    new Section("Web",
                            "Hanging within " + blocks(GameSettings.BAT_SHOOT_RANGE)
                                    + " of you, it stops to spit a web, once every "
                                    + seconds(GameSettings.BAT_ATTACK_COOLDOWN)
                                    + ". The web turns after you wherever you go, until it "
                                    + "hits or vanishes after "
                                    + seconds(GameSettings.BAT_WEB_LIFE_TICKS) + ". If it hits, "
                                    + "it does " + GameSettings.BAT_ATTACK
                                    + " physical damage and binds you for "
                                    + seconds(GameSettings.BAT_WEB_STATUS_TICKS)
                                    + ": you cannot walk, jump or raise your shield. A sword "
                                    + "slash can cut the web out of the air."));
            case SANDWORM -> List.of(
                    new Section("Behavior",
                            "Lives under the ground. While nobody is within "
                                    + blocks(GameSettings.SANDWORM_BREATHE_RANGE)
                                    + ", it puts its head out to breathe. Come closer and it "
                                    + "dives: under the ground nothing reaches it, and it shows "
                                    + "only as stirring sand."),
                    new Section("Attack",
                            "Within " + blocks(GameSettings.SANDWORM_HUNT_RANGE)
                                    + ", it comes out and bites from within "
                                    + blocks(GameSettings.SANDWORM_ATTACK_RANGE) + " for "
                                    + GameSettings.SANDWORM_ATTACK + " physical damage, once every "
                                    + seconds(GameSettings.SANDWORM_ATTACK_COOLDOWN)
                                    + ", until you get away. Hit it while it is out."));
            case GOLEM -> List.of(
                    new Section("Behavior",
                            "A mossy stone colossus: slow, and "
                                    + oneDecimal(GameSettings.GOLEM_HEAVINESS)
                                    + " times as hard as anyone else to push or knock back. It "
                                    + "notices you within " + blocks(GameSettings.GOLEM_SIGHT_RANGE)
                                    + "."),
                    new Section("Slam",
                            "Within " + blocks(GameSettings.GOLEM_ATTACK_RANGE)
                                    + ", it raises its fists for "
                                    + seconds(GameSettings.GOLEM_WINDUP_TICKS)
                                    + ", not moving, then slams the ground: everyone within "
                                    + blocks(GameSettings.GOLEM_SLAM_RADIUS)
                                    + " of where its fists land takes " + GameSettings.GOLEM_ATTACK
                                    + " physical damage and is knocked back "
                                    + blocks(GameSettings.GOLEM_SLAM_KNOCKBACK)
                                    + ". Get away while its fists are up. It slams once every "
                                    + seconds(GameSettings.GOLEM_ATTACK_COOLDOWN) + "."),
                    new Section("Rock",
                            "From further away it throws a rock, once every "
                                    + seconds(GameSettings.GOLEM_THROW_COOLDOWN) + ": "
                                    + GameSettings.GOLEM_ROCK_DAMAGE
                                    + " physical damage, and you are stunned for "
                                    + seconds(GameSettings.GOLEM_ROCK_STATUS_TICKS) + "."));
            case SHADOW_MAGE -> List.of(
                    new Section("Behavior",
                            "A mage in a wide witch's hat. She notices you within "
                                    + blocks(GameSettings.SHADOW_MAGE_SIGHT_RANGE)
                                    + " and keeps you between "
                                    + blocks(GameSettings.SHADOW_MAGE_KEEP_AWAY) + " and "
                                    + blocks(GameSettings.SHADOW_MAGE_KEEP_CLOSE) + " away."),
                    new Section("Dark bolt",
                            "Once every " + seconds(GameSettings.SHADOW_MAGE_ATTACK_COOLDOWN)
                                    + " she casts a dark bolt: " + GameSettings.SHADOW_MAGE_ATTACK
                                    + " magic damage, then it drains 1 hp every "
                                    + seconds(GameSettings.DRAIN_TICKS_PER_HP) + " for "
                                    + seconds(GameSettings.DARK_BOLT_STATUS_TICKS) + "."),
                    new Section("Shadow strike",
                            "Once every " + seconds(GameSettings.SHADOW_MAGE_SKILL_COOLDOWN)
                                    + " she casts her shadow "
                                    + blocks(GameSettings.SHADOW_MAGE_SHADOW_DISTANCE)
                                    + " beside you and chants. "
                                    + seconds(GameSettings.SHADOW_MAGE_SHADOW_TICKS)
                                    + " later she appears at her shadow, draws back for "
                                    + seconds(GameSettings.SHADOW_MAGE_APPEAR_TICKS)
                                    + ", and thrusts at where you stood: "
                                    + GameSettings.SHADOW_MAGE_THRUST_DAMAGE
                                    + " magic damage, reaching "
                                    + blocks(GameSettings.SHADOW_MAGE_THRUST_RANGE)
                                    + " beyond her, as a band of shadow shows. Leave the band "
                                    + "in time and she misses. Stunning her while she chants "
                                    + "stops it. Afterwards she is back where she was."));
            default -> List.of();
        };
    }
}
