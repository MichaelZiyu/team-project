package game.interactor.gameModel.entities.robots;

import game.interactor.gameModel.systems.InteractiveSystem;
import game.data.LoadTextureBoundary;
import game.interactor.gameModel.entities.Entity;
import game.interactor.gameModel.entities.EntityType;
import game.interactor.gameModel.entities.Player;
import game.interactor.gameModel.terrain.Biome;
import game.interactor.gameModel.terrain.Terrain;
import game.interactor.gameModel.terrain.TerrainCoordinates;
import game.interactor.gameModel.core.GameSettings;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

/**
 * Keeps a world's mobs: generates them around each player at night, the fewer there are the more
 * likely, up to a cap, and lets go of those no player is near any more. Which kinds appear depends
 * on the biome where they do; none appear on water, nor in a biome without mobs. A kind of which
 * more are around than its share says is chosen less often, so that a night brings many kinds.
 *
 * <p>Each world has its own, which keeps the time until its next attempt.
 */
public final class MobGenerator {

    /**
     * A kind of mob, how many of its biome's mobs are of it compared to the others, and how many
     * of it are generated together.
     */
    record Kind(EntityType type, double share, int fewest, int most) {

        /** A kind generated alone. */
        Kind(EntityType type, double share) {
            this(type, share, 1, 1);
        }

        /**
         * Returns how likely a group of this kind is chosen, compared to the others: a kind that
         * comes in bigger groups is chosen less often, so that its share counts mobs.
         */
        double groupWeight() {
            return share / ((fewest + most) / 2.0);
        }

        /** Creates one of this kind. */
        Mob create(LoadTextureBoundary textureLoader) {
            return (Mob) type.create("mob-" + UUID.randomUUID(), textureLoader);
        }
    }

    /** Zombies, with their share in a biome. */
    private static Kind zombies(double share) {
        return new Kind(EntityType.ZOMBIE, share, GameSettings.ZOMBIE_MIN_GROUP,
                GameSettings.ZOMBIE_MAX_GROUP);
    }

    /** Creepers, with their share in a biome. */
    private static Kind creepers(double share) {
        return new Kind(EntityType.CREEPER, share, GameSettings.CREEPER_MIN_GROUP,
                GameSettings.CREEPER_MAX_GROUP);
    }

    /** The kinds of each biome that has mobs. */
    private static final Map<Biome, List<Kind>> KINDS = new EnumMap<>(Map.of(
            Biome.PLAINS, List.of(
                    zombies(GameSettings.ZOMBIE_SPAWN_SHARE),
                    creepers(GameSettings.PLAINS_CREEPER_SPAWN_SHARE),
                    new Kind(EntityType.LASER_SNIPER, GameSettings.LASER_SNIPER_SPAWN_SHARE),
                    new Kind(EntityType.SLIME, GameSettings.SLIME_SPAWN_SHARE, 1,
                            GameSettings.SLIME_MAX_GROUP)),
            Biome.DESERT, List.of(
                    zombies(GameSettings.ZOMBIE_SPAWN_SHARE),
                    new Kind(EntityType.FISSION_BEAST, GameSettings.FISSION_BEAST_SPAWN_SHARE),
                    new Kind(EntityType.BAT, GameSettings.BAT_SPAWN_SHARE,
                            GameSettings.BAT_MIN_GROUP, GameSettings.BAT_MAX_GROUP),
                    new Kind(EntityType.SANDWORM, GameSettings.SANDWORM_SPAWN_SHARE)),
            Biome.MOUNTAINS, List.of(
                    zombies(GameSettings.MOUNTAINS_ZOMBIE_SPAWN_SHARE),
                    creepers(GameSettings.MOUNTAINS_CREEPER_SPAWN_SHARE),
                    new Kind(EntityType.GOLEM, GameSettings.GOLEM_SPAWN_SHARE),
                    new Kind(EntityType.SHADOW_MAGE, GameSettings.SHADOW_MAGE_SPAWN_SHARE))));

    private int ticksUntilAttempt = GameSettings.MOB_SPAWN_INTERVAL;

    /**
     * Advances by one tick.
     *
     * @param entities everyone in the world
     * @param night whether it is night
     * @param terrain the world's terrain, whose biomes say which mobs appear where
     * @param textureLoader loads the new mobs' images
     * @return the mobs generated this tick, to add to the world; usually none
     */
    public List<Mob> tick(
            Collection<Entity> entities,
            boolean night,
            Terrain terrain,
            LoadTextureBoundary textureLoader) {
        ticksUntilAttempt--;
        if (ticksUntilAttempt > 0) {
            return List.of();
        }
        ticksUntilAttempt = GameSettings.MOB_SPAWN_INTERVAL;
        List<Mob> mobs = new ArrayList<>();
        for (Entity entity : entities) {
            // In a cave, a player's place is not one in the world.
            if (night && entity instanceof Player player
                    && InteractiveSystem.isPresent(player)) {
                mobs.addAll(generateGroup(player, entities, terrain, textureLoader));
            }
        }
        return mobs;
    }

    /** Generates no mobs, or a group at one random place. */
    private static List<Mob> generateGroup(Player player, Collection<Entity> entities,
            Terrain terrain, LoadTextureBoundary textureLoader) {
        Map<EntityType, Long> around = mobsAround(player, entities);
        long count = around.values().stream().mapToLong(Long::longValue).sum();
        if (Math.random() >= spawnChance(count)) {
            return List.of();
        }
        double[] place = randomPlaceAround(player);
        List<Kind> kinds = kindsAt(terrain, place[0], place[1]);
        if (kinds.isEmpty()) {
            return List.of();
        }
        Kind kind = randomKind(kinds, around);
        int size = ThreadLocalRandom.current().nextInt(kind.fewest(), kind.most() + 1);
        List<Mob> group = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            Mob mob = kind.create(textureLoader);
            mob.setLocation(place[0], place[1]);
            group.add(mob);
        }
        return group;
    }

    /**
     * Returns how likely an attempt generates mobs: certain until half the cap is reached, then
     * less and less likely, and never at the cap.
     *
     * @param around how many mobs are around the player
     */
    static double spawnChance(long around) {
        double free = 1 - (double) around / GameSettings.MOB_CAP;
        return Math.clamp(GameSettings.MOB_SPAWN_CHANCE * free, 0, 1);
    }

    /** Returns the kinds of mob that may appear at a place, in world pixels: none on water. */
    static List<Kind> kindsAt(Terrain terrain, double x, double y) {
        int blockX = TerrainCoordinates.pixelToBlock(x);
        int blockY = TerrainCoordinates.pixelToBlock(y);
        if (terrain.heightAt(blockX, blockY) == 0) {
            return List.of();
        }
        return KINDS.getOrDefault(terrain.biomeAt(blockX, blockY), List.of());
    }

    /**
     * Chooses the kind of a group, so that as many of each kind are seen as its share says; but a
     * kind of which more are around than its share says is chosen less often, the more so the
     * more there are, so that the others come.
     *
     * @param around how many of each kind of mob are around the player
     */
    static Kind randomKind(List<Kind> kinds, Map<EntityType, Long> around) {
        double shares = kinds.stream().mapToDouble(Kind::share).sum();
        long ofTheseKinds = kinds.stream()
                .mapToLong(kind -> around.getOrDefault(kind.type(), 0L))
                .sum();
        double[] weights = new double[kinds.size()];
        double total = 0;
        for (int i = 0; i < weights.length; i++) {
            Kind kind = kinds.get(i);
            double tooMany = around.getOrDefault(kind.type(), 0L)
                    - ofTheseKinds * kind.share() / shares;
            weights[i] = kind.groupWeight() / (1 + GameSettings.MOB_VARIETY * Math.max(0, tooMany));
            total += weights[i];
        }
        double chosen = Math.random() * total;
        for (int i = 0; i < weights.length; i++) {
            chosen -= weights[i];
            if (chosen < 0) {
                return kinds.get(i);
            }
        }
        return kinds.getLast(); // Only if rounding left a little over.
    }

    /**
     * Returns the mobs farther than {@link GameSettings#MOB_DESPAWN_DISTANCE} from every player,
     * which the world lets go of: else they would stay forever where players left them, and
     * crowd out the mobs generated anew.
     *
     * @param entities everyone in the world
     * @return the mobs to remove; none while there is no player, or while one is in a cave,
     *     whose place there says nothing of where they will come back up
     */
    public List<Mob> strays(Collection<Entity> entities) {
        List<Player> players = entities.stream()
                .filter(Player.class::isInstance)
                .map(Player.class::cast)
                .toList();
        if (players.isEmpty() || players.stream().anyMatch(player -> !InteractiveSystem.isPresent(player))) {
            return List.of();
        }
        return entities.stream()
                .filter(Mob.class::isInstance)
                .map(Mob.class::cast)
                .filter(mob -> players.stream().noneMatch(
                        player -> mob.isNear(player, GameSettings.MOB_DESPAWN_DISTANCE)))
                .toList();
    }

    /** Returns how many of each kind of mob are within the simulation distance of a player. */
    private static Map<EntityType, Long> mobsAround(Player player, Collection<Entity> entities) {
        return entities.stream()
                .filter(entity -> entity instanceof Mob mob
                        && mob.isNear(player, GameSettings.SIMULATION_DISTANCE))
                .collect(Collectors.groupingBy(Entity::getType,
                        () -> new EnumMap<>(EntityType.class), Collectors.counting()));
    }

    /** Returns a place neither too close to the player nor too far, anywhere equally likely. */
    private static double[] randomPlaceAround(Player player) {
        double nearest = Math.pow(GameSettings.MOB_SPAWN_MIN_DISTANCE, 2);
        double furthest = Math.pow(GameSettings.SIMULATION_DISTANCE, 2);
        double distance = Math.sqrt(nearest + Math.random() * (furthest - nearest));
        double angle = Math.random() * 2 * Math.PI;
        return new double[]{
                player.getLocation()[0] + distance * Math.cos(angle),
                player.getLocation()[1] + distance * Math.sin(angle)
        };
    }
}
