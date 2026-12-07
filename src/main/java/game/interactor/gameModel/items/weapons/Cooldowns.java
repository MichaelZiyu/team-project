package game.interactor.gamemodel.items.weapons;

import game.interactor.gamemodel.entities.Entity;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * How long each user of a weapon must wait before using it again. Everyone holding a weapon
 * shares the same object, so it counts down for each of them apart.
 */
final class Cooldowns {

  /** A wait: how long it was at first, and how much of it is left, in ticks. */
  private record Wait(int ticks, int left) {}

  private final Map<Entity, Wait> waits = new WeakHashMap<>();

  /** Makes a user wait a number of ticks. */
  void start(Entity user, int ticks) {
    if (ticks > 0) {
      waits.put(user, new Wait(ticks, ticks));
    }
  }

  /** Returns whether a user need not wait. */
  boolean isReady(Entity user) {
    return !waits.containsKey(user);
  }

  /** Returns how much of a user's wait is left, as a share of all of it: 0 if they need not. */
  double shareLeft(Entity user) {
    Wait wait = waits.get(user);
    return wait == null ? 0 : wait.left() / (double) wait.ticks();
  }

  /** Counts every wait down by a tick. */
  void tick() {
    waits.replaceAll((user, wait) -> new Wait(wait.ticks(), wait.left() - 1));
    waits.values().removeIf(wait -> wait.left() <= 0);
  }
}
