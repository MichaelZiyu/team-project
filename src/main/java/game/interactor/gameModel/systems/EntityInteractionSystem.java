package game.interactor.gameModel.systems;

import game.interactor.gameModel.entityStates.Direction;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Queue;

/** Decides what entities' actions do to other entities. */
public final class EntityInteractionSystem {

    /** Everything an entity can do to others. Each is settled in {@link #resolve}. */
    public enum InteractionAction {
        ATTACK
    }

    /** What was broadcast since the last tick. */
    private final Queue<Interaction> interactions = new ArrayDeque<>();

    EntityInteractionSystem() {
    }

    void broadcast(Interaction interaction) {
        interactions.add(interaction);
    }

    /** Settles everything broadcast since the last tick. */
    void tick(Collection<InteractiveEntity> entities) {
        while (!interactions.isEmpty()) {
            resolve(interactions.remove(), entities);
        }
    }

    private void resolve(Interaction interaction, Collection<InteractiveEntity> entities) {
        switch (interaction.action()) {
            case ATTACK -> attack(interaction, entities);
        }
    }

    /** Hurts every enemy the attack reaches, and knocks them back. */
    private void attack(Interaction interaction, Collection<InteractiveEntity> entities) {
        InteractiveEntity attacker = interaction.actor();
        Direction direction = interaction.direction();
        Attack attack = attacker.getAttack();
        for (InteractiveEntity target : entities) {
            if (canHurt(attacker, target) && attack.reaches(attacker, direction, target)) {
                target.getStats().takeDamage(attack.damage());
                target.knockBack(
                        direction.x() * attack.knockback(), direction.y() * attack.knockback());
            }
        }
    }

    private static boolean canHurt(InteractiveEntity attacker, InteractiveEntity target) {
        return target.isLocal()
                && target.getTeam() != attacker.getTeam()
                && attacker.isCollidable()
                && target.isCollidable();
    }

    /** Forgets everything not settled yet. */
    void clear() {
        interactions.clear();
    }
}
