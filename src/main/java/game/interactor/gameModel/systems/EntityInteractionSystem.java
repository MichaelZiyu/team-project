package game.interactor.gameModel.systems;

import game.interactor.gameModel.entityStates.Direction;
import game.interactor.outputData.SystemCommand;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Queue;

/** Decides what entities' actions do to other entities. */
public final class EntityInteractionSystem {

    /** Everything an entity can do to others. Each is settled in {@link #resolve}. */
    public enum InteractionAction {
        ATTACK
    }

    /** What was broadcast since the last tick. */
    private final Queue<Interaction> interactions = new ArrayDeque<>();

    /** What the last tick's interactions do to players, for every computer to be told. */
    private final List<SystemCommand> commands = new ArrayList<>();

    EntityInteractionSystem() {
    }

    void broadcast(Interaction interaction) {
        interactions.add(interaction);
    }

    /** Settles everything broadcast since the last tick. */
    void tick(Collection<InteractiveEntity> entities) {
        commands.clear();
        while (!interactions.isEmpty()) {
            resolve(interactions.remove(), entities);
        }
    }

    private void resolve(Interaction interaction, Collection<InteractiveEntity> entities) {
        switch (interaction.action()) {
            case ATTACK -> attack(interaction, entities);
        }
    }

    /**
     * Hurts everyone the attack reaches, and knocks them back. Mobs are only in
     * this computer's world, so it happens to them at once; players are in
     * everyone's, so it becomes a command.
     */
    private void attack(Interaction interaction, Collection<InteractiveEntity> entities) {
        InteractiveEntity attacker = interaction.actor();
        Direction direction = interaction.direction();
        Attack attack = attacker.getAttack();
        for (InteractiveEntity target : entities) {
            if (canHurt(attacker, target) && attack.reaches(attacker, direction, target)) {
                SystemCommand command = new SystemCommand(
                        target.getId(),
                        attack.damage(),
                        direction.x() * attack.knockback(),
                        direction.y() * attack.knockback());
                if (target.getTeam() == Team.PLAYERS) {
                    commands.add(command);
                } else {
                    apply(command, target);
                }
            }
        }
    }

    private static boolean canHurt(InteractiveEntity attacker, InteractiveEntity target) {
        return target != attacker
                && attacker.getTeam().canHurt(target.getTeam())
                && attacker.isCollidable()
                && target.isCollidable();
    }

    private static void apply(SystemCommand command, InteractiveEntity target) {
        target.getStats().takeDamage(command.damage());
        target.knockBack(command.knockbackX(), command.knockbackY());
    }

    /** Returns what the last tick's interactions do to players. */
    List<SystemCommand> getCommands() {
        return List.copyOf(commands);
    }

    /** Carries out commands on the entities this computer decides about, if they are in reach. */
    void execute(List<SystemCommand> received, Collection<InteractiveEntity> entities) {
        for (SystemCommand command : received) {
            for (InteractiveEntity entity : entities) {
                if (entity.getId().equals(command.targetId())
                        && entity.isLocal()
                        && entity.isCollidable()) {
                    apply(command, entity);
                }
            }
        }
    }

    /** Forgets everything not settled yet. */
    void clear() {
        interactions.clear();
        commands.clear();
    }
}
