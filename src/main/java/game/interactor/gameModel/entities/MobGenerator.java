package game.interactor.gameModel.entities;

import game.data.LoadTextureBoundary;
import game.settings.GameSettings;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/** Generates mobs around the player at night: the fewer there are, the more likely. */
public final class MobGenerator {

    private static int ticksUntilAttempt = GameSettings.MOB_SPAWN_INTERVAL;

    private MobGenerator() {
    }

    /**
     * Advances by one tick.
     *
     * @param player this computer's player
     * @param entities everyone in the world
     * @param night whether it is night
     * @param textureLoader loads the new mobs' images
     * @return the mobs generated this tick, to add to the world; usually none
     */
    public static List<Mob> tick(
            Player player,
            Collection<Entity> entities,
            boolean night,
            LoadTextureBoundary textureLoader) {
        ticksUntilAttempt--;
        if (ticksUntilAttempt > 0) {
            return List.of();
        }
        ticksUntilAttempt = GameSettings.MOB_SPAWN_INTERVAL;
        // In a cave, the player's place is not one in the world.
        return night && player.isCollidable()
                ? generateGroup(player, entities, textureLoader)
                : List.of();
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
            Mob mob = new Zombie("zombie-" + UUID.randomUUID(), textureLoader);
            mob.setLocation(place[0], place[1]);
            group.add(mob);
        }
        return group;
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
