package game.interactor.gameModel.systems;

import game.interactor.gameModel.systems.systemBoundaries.Altitude;
import game.interactor.gameModel.core.Sound;
import game.interactor.gameModel.entityStates.StatusType;
import game.interactor.gameModel.systems.systemBoundaries.Damageable;
import game.interactor.gameModel.systems.systemBoundaries.ExperienceGainer;
import game.interactor.gameModel.systems.systemBoundaries.HitOutcome;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.interactor.gameModel.systems.systemBoundaries.StatusHolder;
import game.interactor.gameModel.systems.systemBoundaries.PhysicsCommand;
import game.interactor.interactions.Attack;
import game.interactor.interactions.Interaction;
import game.interactor.outputData.commands.CutCommand;
import game.interactor.outputData.commands.EffectCommand;
import game.interactor.outputData.commands.HitCommand;
import game.interactor.outputData.commands.KillCommand;
import game.interactor.outputData.commands.SoundCommand;
import game.interactor.outputData.commands.StatusCommand;
import game.interactor.outputData.commands.SummonCommand;
import game.interactor.outputData.commands.SystemCommand;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Queue;

/** Decides what entities' attacks do to other entities, and what hits do to those they hit. */
final class EntityInteractionSystem {

    private final PhysicsSystem physics;
    private final SoundSystem sounds;
    private final BulletSystem bullets;

    /** The attacks broadcast since the last tick. */
    private final Queue<Interaction> interactions = new ArrayDeque<>();

    /** Commands announced since the last tick, to be told with the next one's. */
    private final List<SystemCommand> announced = new ArrayList<>();

    /** What happened in the last tick, for every computer to be told. */
    private final List<SystemCommand> commands = new ArrayList<>();

    /**
     * Creates the system.
     *
     * @param physics moves those who are knocked back
     * @param sounds makes the sounds it is told about
     * @param bullets the bullets in the air, which attacks may strike down
     */
    EntityInteractionSystem(PhysicsSystem physics, SoundSystem sounds, BulletSystem bullets) {
        this.physics = physics;
        this.sounds = sounds;
        this.bullets = bullets;
    }

    void broadcast(Interaction interaction) {
        interactions.add(interaction);
    }

    void announce(SystemCommand command) {
        announced.add(command);
    }

    /** Settles everything broadcast since the last tick. */
    void tick(Collection<InteractiveEntity> entities) {
        commands.clear();
        commands.addAll(announced);
        announced.clear();
        while (!interactions.isEmpty()) {
            attack(interactions.remove(), entities);
        }
    }

    /**
     * Commands what the attack does, such as hurting and knocking back everyone it hits. It
     * happens once the command comes back, on the computer that decides about them.
     */
    private void attack(Interaction interaction, Collection<InteractiveEntity> entities) {
        InteractiveEntity attacker = interaction.actor();
        Attack attack = interaction.attack();
        List<InteractiveEntity> targets = entities.stream()
                .filter(target -> attack.reaches(target.getAltitude()))
                .filter(target -> attack.hurtsEveryone()
                        ? Hostility.canReach(attacker, target)
                        : Hostility.canHurt(attacker, target))
                .toList();
        List<? extends SystemCommand> done = attack.hit(
                attacker, interaction.direction(), targets, bullets.flyingAt(attacker));
        for (SystemCommand command : done) {
            if (command instanceof CutCommand cut) {
                bullets.cut(cut); // At once here, before the bullet flies on; the others are told.
            }
        }
        commands.addAll(done);
    }

    /** Returns those alive it may hurt within a distance, in pixels, the nearest first. */
    List<InteractiveEntity> findEnemies(
            InteractiveEntity entity, double distance, Collection<InteractiveEntity> entities) {
        return entities.stream()
                .filter(other -> other instanceof Damageable damageable && damageable.isAlive())
                .filter(other -> Hostility.canHurt(entity, other))
                .filter(other -> other.getAltitude() != Altitude.UNDERGROUND)
                .filter(other -> entity.distanceTo(other) <= distance)
                .sorted(Comparator.comparingDouble(entity::distanceTo))
                .toList();
    }

    /** Returns what happened in the last tick. */
    List<SystemCommand> getCommands() {
        return List.copyOf(commands);
    }

    /** Carries out commands on the entities they are about. */
    void execute(List<SystemCommand> received, Collection<InteractiveEntity> entities) {
        for (SystemCommand command : received) {
            switch (command) {
                case HitCommand hit -> find(hit.targetId(), entities, Damageable.class)
                        .forEach(target -> takeHit(target, hit));
                case KillCommand kill -> find(kill.killerId(), entities, ExperienceGainer.class)
                        .stream()
                        .filter(InteractiveEntity::isLocal)
                        .forEach(killer -> killer.gainExp(kill.exp()));
                case StatusCommand given -> find(given.targetId(), entities, StatusHolder.class)
                        .forEach(target -> target.addStatus(given.status().create(given.ticks())));
                case SummonCommand summon -> bullets.summon(summon, entities);
                case CutCommand cut -> bullets.cut(cut);
                case EffectCommand shown -> {
                    // Whoever made it saw it at once; the others see it now.
                    if (find(shown.sourceId(), entities).stream().noneMatch(InteractiveEntity::isLocal)) {
                        InteractiveSystem.showLook(shown.look(), shown.x(), shown.y());
                    }
                }
                case SoundCommand made ->
                        sounds.play(made.sound(), made.skin(), made.x(), made.y());
            }
        }
    }

    private static List<InteractiveEntity> find(
            String id, Collection<InteractiveEntity> entities) {
        return find(id, entities, InteractiveEntity.class);
    }

    /** Returns those of an ID that can do what a command asks of them. */
    private static <T extends InteractiveEntity> List<T> find(
            String id, Collection<InteractiveEntity> entities, Class<T> able) {
        return entities.stream()
                .filter(entity -> entity.getId().equals(id))
                .filter(able::isInstance)
                .map(able::cast)
                .toList();
    }

    /**
     * Has an entity this computer decides about, if it is in reach, take a hit: it decides what
     * comes of it. Hurt, it is knocked back; killed, its attacker is told; parrying, its attacker
     * is stunned instead.
     */
    private void takeHit(Damageable target, HitCommand hit) {
        if (!target.isLocal()) {
            return;
        }
        HitOutcome outcome =
                target.takeHit(hit.damage(), hit.type(), hit.inflicts(), hit.inflictTicks());
        switch (outcome) {
            case PARRIED -> announce(new StatusCommand(StatusType.STUN, hit.attackerId()));
            case IGNORED -> { }
            case HURT, KILLED -> {
                if (outcome == HitOutcome.KILLED) {
                    announce(new KillCommand(hit.attackerId(), target.getKillExp()));
                }
                physics.submit(new PhysicsCommand(
                        target, hit.knockbackX(), hit.knockbackY(), hit.launch()));
            }
        }
    }

    /** Forgets everything not settled yet. */
    void clear() {
        interactions.clear();
        announced.clear();
        commands.clear();
    }
}
