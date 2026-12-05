package game.interactor.gameModel.items.weapons;

import game.interactor.gameModel.entities.Entity;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * How long each user of a weapon must wait before using it again. Everyone holding a weapon
 * shares the same object, so it counts down for each of them apart.
 */
final class Cooldowns {

    private final Map<Entity, Integer> remaining = new WeakHashMap<>();

    /** Makes a user wait a number of ticks. */
    void start(Entity user, int ticks) {
        if (ticks > 0) {
            remaining.put(user, ticks);
        }
    }

    /** Returns whether a user need not wait. */
    boolean isReady(Entity user) {
        return !remaining.containsKey(user);
    }

    /** Counts every wait down by a tick. */
    void tick() {
        remaining.replaceAll((user, ticks) -> ticks - 1);
        remaining.values().removeIf(ticks -> ticks <= 0);
    }
}
