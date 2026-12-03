package game.interactor.gameModel.systems;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Queue;

/** Decides what entities' actions do to other entities. */
final class EntityInteractionSystem {

    /** Attacks broadcast since the last tick. */
    private final Queue<Attack> attacks = new ArrayDeque<>();

    void broadcast(Attack attack) {
        attacks.add(attack);
    }

    /** Settles everything broadcast since the last tick. */
    void tick(Collection<InteractiveEntity> entities) {
        while (!attacks.isEmpty()) {
            resolve(attacks.remove(), entities);
        }
    }

    /**
     * Decides whom an attack hits and what it does to their statistics.
     * Attacks deliberately do nothing yet.
     */
    private void resolve(Attack attack, Collection<InteractiveEntity> entities) {
    }

    /** Forgets everything not settled yet. */
    void clear() {
        attacks.clear();
    }
}
