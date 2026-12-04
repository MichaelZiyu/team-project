package game.interactor.gameModel.entities.robots;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.entities.Entity;
import game.interactor.gameModel.entities.Player;
import game.settings.GameSettings;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BiFunction;

/** Generates mobs around each player at night: the fewer there are, the more likely. */
public final class MobGenerator {

    /** A kind of mob, and how often it is generated, compared to the others. */
    private record Kind(double share, BiFunction<String, LoadTextureBoundary, Mob> constructor) {
    }

    private static final List<Kind> KINDS = List.of(
            new Kind(GameSettings.ZOMBIE_SPAWN_SHARE, Zombie::new),
            new Kind(GameSettings.CREEPER_SPAWN_SHARE, Creeper::new));

    /** What the shares add up to, which each is a part of. */
    private static final double ALL_SHARES = KINDS.stream().mapToDouble(Kind::share).sum();

    private static int ticksUntilAttempt = GameSettings.MOB_SPAWN_INTERVAL;

    private MobGenerator() {
    }

    /**
     * Advances by one tick.
     *
     * @param entities everyone in the world
     * @param night whether it is night
     * @param textureLoader loads the new mobs' images
     * @return the mobs generated this tick, to add to the world; usually none
     */
    public static List<Mob> tick(
            Collection<Entity> entities,
            boolean night,
            LoadTextureBoundary textureLoader) {
        ticksUntilAttempt--;
        if (ticksUntilAttempt > 0) {
            return List.of();
        }
        ticksUntilAttempt = GameSettings.MOB_SPAWN_INTERVAL;
        List<Mob> mobs = new ArrayList<>();
        for (Entity entity : entities) {
            // In a cave, a player's place is not one in the world.
            if (night && entity instanceof Player player && player.isCollidable()) {
                mobs.addAll(generateGroup(player, entities, textureLoader));
            }
        }
        return mobs;
    }

    /** Generates no mobs, or a group at one random place. */
    private static List<Mob> generateGroup(
            Player player, Collection<Entity> entities, LoadTextureBoundary textureLoader) {
        double chance = GameSettings.MOB_SPAWN_CHANCE / (1 + countMobsAround(player, entities));
        if (Math.random() >= chance) {
            return List.of();
        }
        int size = ThreadLocalRandom.current().nextInt(
                GameSettings.MOB_SPAWN_MIN_GROUP, GameSettings.MOB_SPAWN_MAX_GROUP + 1);
        double[] place = randomPlaceAround(player);
        List<Mob> group = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            Mob mob = randomKind().constructor().apply("mob-" + UUID.randomUUID(), textureLoader);
            mob.setLocation(place[0], place[1]);
            group.add(mob);
        }
        return group;
    }

    /** Chooses a kind, as likely as its share is large. */
    private static Kind randomKind() {
        double chosen = Math.random() * ALL_SHARES;
        for (Kind kind : KINDS) {
            chosen -= kind.share();
            if (chosen < 0) {
                return kind;
            }
        }
        return KINDS.getLast(); // Only if rounding left a little over.
    }

    private static long countMobsAround(Player player, Collection<Entity> entities) {
        return entities.stream()
                .filter(entity -> entity instanceof Mob mob
                        && mob.isNear(player, GameSettings.SIMULATION_DISTANCE))
                .count();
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
