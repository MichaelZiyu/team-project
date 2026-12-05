package game.interactor.gameModel.systems;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.Effect;
import game.interactor.gameModel.Skin;
import game.interactor.gameModel.Sound;
import game.interactor.gameModel.Texture;
import game.interactor.gameModel.bullets.Bullet;
import game.interactor.gameModel.bullets.BulletType;
import game.interactor.gameModel.entityStates.StatusType;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.interactor.gameModel.systems.systemBoundaries.PhysicsCommand;
import game.interactor.interactions.Attack;
import game.interactor.interactions.Interaction;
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
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;

/** Decides what entities' attacks and bullets do to other entities. */
final class EntityInteractionSystem {

    /** Every kind of bullet's animation, which each bullet gets a copy of. */
    private static final Map<BulletType, Texture> BULLET_TEXTURES = new EnumMap<>(BulletType.class);

    /** Every kind of bullet's explosion, which each explosion gets a copy of. */
    private static final Map<BulletType, Texture> EXPLOSION_TEXTURES =
            new EnumMap<>(BulletType.class);

    private final PhysicsSystem physics;
    private final SoundSystem sounds;

    /** The attacks broadcast since the last tick. */
    private final Queue<Interaction> interactions = new ArrayDeque<>();

    /** Commands announced since the last tick, to be told with the next one's. */
    private final List<SystemCommand> announced = new ArrayList<>();

    /** What happened in the last tick, for every computer to be told. */
    private final List<SystemCommand> commands = new ArrayList<>();

    /** The bullets in the air. */
    private final List<Bullet> bullets = new ArrayList<>();

    /**
     * Creates the system.
     *
     * @param physics moves those who are knocked back
     * @param sounds makes the sounds it is told about
     */
    EntityInteractionSystem(PhysicsSystem physics, SoundSystem sounds) {
        this.physics = physics;
        this.sounds = sounds;
    }

    void loadTexture(LoadTextureBoundary loader) {
        for (BulletType type : BulletType.values()) {
            BULLET_TEXTURES.put(type, type.loadTexture(loader));
            EXPLOSION_TEXTURES.put(type, type.loadExplosion(loader));
        }
    }

    void broadcast(Interaction interaction) {
        interactions.add(interaction);
    }

    void announce(SystemCommand command) {
        announced.add(command);
    }

    /** Settles everything broadcast since the last tick, and moves the bullets on. */
    void tick(Collection<InteractiveEntity> entities) {
        commands.clear();
        commands.addAll(announced);
        announced.clear();
        while (!interactions.isEmpty()) {
            attack(interactions.remove(), entities);
        }
        for (Bullet bullet : bullets) {
            fly(bullet, entities);
        }
        bullets.removeIf(Bullet::isOver);
    }

    /**
     * Commands what the attack does, such as hurting and knocking back everyone it hits. It
     * happens once the command comes back, on the computer that decides about them.
     */
    private void attack(Interaction interaction, Collection<InteractiveEntity> entities) {
        InteractiveEntity attacker = interaction.actor();
        Attack attack = interaction.attack();
        List<InteractiveEntity> targets = entities.stream()
                .filter(target -> attack.hurtsEveryone()
                        ? canReach(attacker, target)
                        : canHurt(attacker, target))
                .toList();
        commands.addAll(attack.hit(attacker, interaction.direction(), targets));
    }

    /**
     * Moves a bullet, which explodes once it touches someone. Every computer shows that, but only
     * its owner's decides whom it hurts.
     */
    private void fly(Bullet bullet, Collection<InteractiveEntity> entities) {
        bullet.tick();
        List<InteractiveEntity> targets = entities.stream()
                .filter(target -> canHurt(bullet.getOwner(), target))
                .toList();
        if (targets.stream().noneMatch(bullet::touches)) {
            return;
        }
        bullet.end();
        sounds.play(Sound.BULLET_EXPLODE, Skin.DEFAULT, bullet);
        double[] location = bullet.getLocation();
        InteractiveSystem.show(new Effect(
                EXPLOSION_TEXTURES.get(bullet.getType()).copy(),
                location[0], location[1] + bullet.getElevation()));
        if (bullet.getOwner().isLocal()) {
            commands.addAll(bullet.explode(targets));
        }
    }

    /** Returns those alive it may hurt within a distance, in pixels, the nearest first. */
    List<InteractiveEntity> findEnemies(
            InteractiveEntity entity, double distance, Collection<InteractiveEntity> entities) {
        return entities.stream()
                .filter(other -> canHurt(entity, other) && other.getStats().getHp() > 0)
                .filter(other -> entity.distanceTo(other) <= distance)
                .sorted(Comparator.comparingDouble(entity::distanceTo))
                .toList();
    }

    private static boolean canHurt(InteractiveEntity attacker, InteractiveEntity target) {
        return canReach(attacker, target) && attacker.getTeam().canHurt(target.getTeam());
    }

    private static boolean canReach(InteractiveEntity attacker, InteractiveEntity target) {
        return target != attacker
                && attacker.isCollidable()
                && target.isCollidable();
    }

    /** Returns what happened in the last tick. */
    List<SystemCommand> getCommands() {
        return List.copyOf(commands);
    }

    List<Bullet> getBullets() {
        return List.copyOf(bullets);
    }

    /** Carries out commands on the entities they are about. */
    void execute(List<SystemCommand> received, Collection<InteractiveEntity> entities) {
        for (SystemCommand command : received) {
            switch (command) {
                case HitCommand hit -> find(hit.targetId(), entities)
                        .forEach(target -> takeHit(target, hit));
                case KillCommand kill -> find(kill.killerId(), entities).stream()
                        .filter(InteractiveEntity::isLocal)
                        .forEach(killer -> killer.gainExp(kill.exp()));
                case StatusCommand given -> find(given.targetId(), entities)
                        .forEach(target -> target.addStatus(given.status().create()));
                case SummonCommand summon -> find(summon.ownerId(), entities)
                        .forEach(owner -> summon(owner, summon));
                case SoundCommand made ->
                        sounds.play(made.sound(), made.skin(), made.x(), made.y());
            }
        }
    }

    private static List<InteractiveEntity> find(
            String id, Collection<InteractiveEntity> entities) {
        return entities.stream().filter(entity -> entity.getId().equals(id)).toList();
    }

    /**
     * Hurts and knocks back an entity this computer decides about, if it is in reach. One that
     * parries is left alone, and its attacker stunned instead. Its attacker is told if it dies.
     */
    private void takeHit(InteractiveEntity target, HitCommand hit) {
        if (!target.isLocal() || !target.isCollidable()) {
            return;
        }
        if (target.isParrying()) {
            target.makeSound(Sound.PARRY);
            announce(new StatusCommand(StatusType.STUN, hit.attackerId()));
            return;
        }
        if (target.isInvincible()) {
            return;
        }
        boolean wasAlive = target.getStats().getHp() > 0;
        target.takeDamage(hit.damage());
        if (wasAlive && target.getStats().getHp() == 0) {
            announce(new KillCommand(hit.attackerId(), target.getStats().getMaxHp()));
        }
        physics.submit(new PhysicsCommand(
                target, hit.knockbackX(), hit.knockbackY(), hit.launch()));
    }

    private void summon(InteractiveEntity owner, SummonCommand summon) {
        Texture texture = BULLET_TEXTURES.get(summon.bullet()).copy();
        bullets.add(summon.bullet().create(
                texture, owner, summon.x(), summon.y(),
                summon.directionX(), summon.directionY()));
    }

    /** Forgets everything not settled yet, and every bullet. */
    void clear() {
        interactions.clear();
        announced.clear();
        commands.clear();
        bullets.clear();
    }
}
