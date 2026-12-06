package game.interactor.gameModel.systems;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.Effect;
import game.interactor.gameModel.Skin;
import game.interactor.gameModel.combat.bullets.Bullet;
import game.interactor.gameModel.combat.bullets.BulletType;
import game.interactor.gameModel.combat.bullets.Trail;
import game.interactor.gameModel.core.Sound;
import game.interactor.gameModel.core.Texture;
import game.interactor.gameModel.systems.systemBoundaries.Altitude;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.interactor.outputData.commands.CutCommand;
import game.interactor.outputData.commands.HitCommand;
import game.interactor.outputData.commands.SummonCommand;
import game.interactor.outputData.commands.SystemCommand;

import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Keeps the bullets in the air: summons them, flies them, and decides what they do to the
 * entities they reach and to each other, showing and sounding it.
 */
final class BulletSystem {

    /** Every kind of bullet's animation, which each bullet gets a copy of. */
    private static final Map<BulletType, Texture[]> BULLET_TEXTURES =
            new EnumMap<>(BulletType.class);

    /** Every kind of bullet's explosion, which each explosion gets a copy of. */
    private static final Map<BulletType, Texture> EXPLOSION_TEXTURES =
            new EnumMap<>(BulletType.class);

    /** The trails of the kinds of bullets that leave one, each of the ways they may go. */
    private static final Map<BulletType, Trail> TRAILS = new EnumMap<>(BulletType.class);

    /** The bursts of the kinds of bullets that are caught back. */
    private static final Map<BulletType, Texture> CATCH_TEXTURES =
            new EnumMap<>(BulletType.class);

    /** How the kinds of bullets that look otherwise at rest look then. */
    private static final Map<BulletType, Texture> RESTING_TEXTURES =
            new EnumMap<>(BulletType.class);

    /** How far a bullet struck down may have flown on, on another computer, in pixels. */
    private static final double CUT_REACH = 128;

    private final SoundSystem sounds;

    /** Those among the others, who can be reached. */
    private final Collection<? extends InteractiveEntity> present;

    /**
     * The bullets in the air, each with who summoned it, in the order they were summoned: every
     * computer flies them in the same order.
     */
    private final Map<Bullet, InteractiveEntity> owners = new LinkedHashMap<>();

    /** What the bullets did in the last tick, for every computer to be told. */
    private final List<SystemCommand> commands = new ArrayList<>();

    /**
     * Creates the system.
     *
     * @param sounds makes the sounds of bullets hitting and exploding
     * @param present those among the others; a bullet whose owner is not, as in a cave, vanishes
     */
    BulletSystem(SoundSystem sounds, Collection<? extends InteractiveEntity> present) {
        this.sounds = sounds;
        this.present = present;
    }

    void loadTexture(LoadTextureBoundary loader) {
        for (BulletType type : BulletType.values()) {
            BULLET_TEXTURES.put(type, type.loadTextures(loader));
            EXPLOSION_TEXTURES.put(type, type.loadExplosion(loader));
            Trail trail = type.loadTrail(loader);
            if (trail != null) {
                TRAILS.put(type, trail);
            }
            Texture burst = type.loadCatch(loader);
            if (burst != null) {
                CATCH_TEXTURES.put(type, burst);
            }
            Texture resting = type.loadResting(loader);
            if (resting != null) {
                RESTING_TEXTURES.put(type, resting);
            }
        }
    }

    /** Moves every bullet on, and forgets those that are over. */
    void tick(Collection<InteractiveEntity> entities) {
        commands.clear();
        for (Bullet bullet : owners.keySet()) {
            fly(bullet, entities);
        }
        owners.keySet().removeIf(this::isOver);
    }

    /**
     * Returns whether a bullet has vanished: by itself, or because who summoned it left for
     * somewhere others are not, such as a cave.
     */
    private boolean isOver(Bullet bullet) {
        return bullet.isOver() || !present.contains(owners.get(bullet));
    }

    /** Returns the bullets still in the air that an entity may be hurt by, with their owners. */
    Map<Bullet, InteractiveEntity> flyingAt(InteractiveEntity target) {
        Map<Bullet, InteractiveEntity> flying = new LinkedHashMap<>();
        owners.forEach((bullet, owner) -> {
            if (!isOver(bullet) && Hostility.canHurt(owner, target)) {
                flying.put(bullet, owner);
            }
        });
        return flying;
    }

    /**
     * Moves a bullet, which explodes once it touches someone. Every computer shows that, but only
     * its owner's decides whom it hurts.
     */
    private void fly(Bullet bullet, Collection<InteractiveEntity> entities) {
        if (isOver(bullet)) {
            return; // Struck down this tick, before its turn to fly.
        }
        InteractiveEntity owner = owners.get(bullet);
        bullet.forgetTargetUnlessAmong(present);
        bullet.fly(owner);
        leaveTrail(bullet);
        if (bullet.isCaught()) {
            showCatch(bullet, owner);
            return;
        }
        // Bullets fly: they reach those in the air too, but not those under the ground.
        List<InteractiveEntity> targets = entities.stream()
                .filter(target -> target.getAltitude() != Altitude.UNDERGROUND)
                .filter(target -> Hostility.canHurt(owner, target))
                .toList();
        if (bullet.explodesNow()) {
            burst(bullet);
            if (owner.isLocal()) {
                commands.addAll(bullet.explode(owner, targets));
            }
            return;
        }
        // Every computer sees the same bullets fly, so each strikes them down for itself.
        owners.keySet().stream()
                .filter(other -> other != bullet && !isOver(other)
                        && Hostility.canHurt(owner, owners.get(other))
                        && bullet.strikesDown(other))
                .toList()
                .forEach(this::burst);
        List<InteractiveEntity> touched = targets.stream().filter(bullet::touches).toList();
        if (touched.isEmpty()) {
            return;
        }
        if (bullet.sticks()) {
            // Into the first it reached on its way, on every computer.
            double[] from = bullet.getLastLocation();
            InteractiveEntity hit = touched.stream()
                    .min(Comparator.comparingDouble(target -> target.getSeenMiddle()
                            .distance(from[0], from[1])))
                    .orElseThrow();
            List<HitCommand> hits = bullet.stickInto(owner, hit);
            sounds.play(bullet.getHitSound(), Skin.DEFAULT,
                bullet.getLocation()[0], bullet.getLocation()[1]); // Where its owner is.
            if (owner.isLocal()) {
                commands.addAll(hits);
            }
            return;
        }
        if (bullet.pierces()) {
            // On through them: it hits each of them once, and goes on, seen to hit each.
            touched = bullet.passThrough(touched);
            if (touched.isEmpty()) {
                return;
            }
            sounds.play(bullet.getType().getExplosionSound(), Skin.DEFAULT,
                bullet.getLocation()[0], bullet.getLocation()[1]); // Where its owner is.
            for (InteractiveEntity hit : touched) {
                Point2D middle = hit.getSeenMiddle();
                showExplosion(bullet, middle.getX(), middle.getY());
            }
        } else {
            bullet.end();
            showExplosion(bullet);
        }
        if (owner.isLocal()) {
            commands.addAll(bullet.explode(owner, bullet.pierces() ? touched : targets));
        }
    }

    /** Shows the trail a bullet left along where it flew this tick, if its kind leaves one. */
    private void leaveTrail(Bullet bullet) {
        Trail trail = TRAILS.get(bullet.getType());
        double[] from = bullet.getLastLocation();
        double[] to = bullet.getLocation();
        if (trail == null || from[0] == to[0] && from[1] == to[1]) {
            return;
        }
        InteractiveSystem.show(new Effect(trail.between(from, to),
                (from[0] + to[0]) / 2, (from[1] + to[1]) / 2));
    }

    /** Shows and sounds a bullet caught back by its owner bursting in their hand. */
    private void showCatch(Bullet bullet, InteractiveEntity owner) {
        sounds.play(Sound.SPEAR_CATCH, Skin.DEFAULT, owner);
        Texture burst = CATCH_TEXTURES.get(bullet.getType());
        if (burst != null) {
            Point2D hand = owner.getSeenMiddle();
            InteractiveSystem.show(new Effect(burst.copy(), hand.getX(), hand.getY()));
        }
    }

    /** Makes a bullet vanish, as it is seen and heard to explode. */
    private void burst(Bullet bullet) {
        bullet.end();
        showExplosion(bullet);
    }

    /** Shows and sounds a bullet exploding where it is. */
    private void showExplosion(Bullet bullet) {
        sounds.play(bullet.getType().getExplosionSound(), Skin.DEFAULT,
                bullet.getLocation()[0], bullet.getLocation()[1]); // Where its owner is.
        double[] location = bullet.getLocation();
        showExplosion(bullet, location[0], location[1]);
    }

    /** Shows a bullet exploding, or hitting someone, at a place. */
    private void showExplosion(Bullet bullet, double x, double y) {
        InteractiveSystem.show(new Effect(EXPLOSION_TEXTURES.get(bullet.getType()).copy(), x, y));
    }

    /** Summons a bullet, registered as its owner's, if they are here. */
    void summon(SummonCommand summon, Collection<InteractiveEntity> entities) {
        find(summon.ownerId(), entities).forEach(owner -> summon(owner, summon, entities));
    }

    private void summon(
            InteractiveEntity owner, SummonCommand summon, Collection<InteractiveEntity> entities) {
        Texture texture = summon.bullet()
                .pick(BULLET_TEXTURES.get(summon.bullet()), summon.directionX(), summon.directionY())
                .copy();
        Bullet bullet = summon.bullet().create(
                texture, summon.x(), summon.y(),
                summon.directionX(), summon.directionY(), summon.range());
        if (summon.targetId() != null) {
            find(summon.targetId(), entities).forEach(bullet::homeIn);
        }
        Texture resting = RESTING_TEXTURES.get(summon.bullet());
        if (resting != null) {
            bullet.setRestingTexture(resting.copy());
        }
        owners.put(bullet, owner);
    }

    /**
     * Makes a bullet struck down vanish: the nearest of its owner's to where it was struck, which
     * may have flown on since. It is gone already on the computer of whoever struck it.
     */
    void cut(CutCommand cut) {
        owners.entrySet().stream()
                .filter(entry -> !isOver(entry.getKey())
                        && entry.getValue().getId().equals(cut.ownerId()))
                .map(Map.Entry::getKey)
                .filter(bullet -> distance(bullet, cut) <= CUT_REACH)
                .min(Comparator.comparingDouble(bullet -> distance(bullet, cut)))
                .ifPresent(this::burst);
    }

    private static double distance(Bullet bullet, CutCommand cut) {
        return Math.hypot(bullet.getLocation()[0] - cut.x(), bullet.getLocation()[1] - cut.y());
    }

    private static List<InteractiveEntity> find(
            String id, Collection<InteractiveEntity> entities) {
        return entities.stream().filter(entity -> entity.getId().equals(id)).toList();
    }

    /** Returns what the bullets did in the last tick. */
    List<SystemCommand> getCommands() {
        return List.copyOf(commands);
    }

    List<Bullet> getBullets() {
        return List.copyOf(owners.keySet());
    }

    /** Returns the bullets an entity summoned that are still in the air. */
    List<Bullet> getBulletsOf(InteractiveEntity owner) {
        return owners.entrySet().stream()
                .filter(entry -> entry.getValue() == owner && !isOver(entry.getKey()))
                .map(Map.Entry::getKey)
                .toList();
    }

    /** Forgets every bullet and what they did. */
    void clear() {
        owners.clear();
        commands.clear();
    }
}
