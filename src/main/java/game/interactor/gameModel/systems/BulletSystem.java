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

import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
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

    /** The bullets in the air. */
    private final List<Bullet> bullets = new ArrayList<>();

    /** What the bullets did in the last tick, for every computer to be told. */
    private final List<SystemCommand> commands = new ArrayList<>();

    /**
     * Creates the system.
     *
     * @param sounds makes the sounds of bullets hitting and exploding
     */
    BulletSystem(SoundSystem sounds) {
        this.sounds = sounds;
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
        for (Bullet bullet : bullets) {
            fly(bullet, entities);
        }
        bullets.removeIf(Bullet::isOver);
    }

    /** Returns the bullets still in the air that an entity may be hurt by. */
    List<Bullet> flyingAt(InteractiveEntity target) {
        return bullets.stream()
                .filter(bullet -> !bullet.isOver() && Hostility.canHurt(bullet.getOwner(), target))
                .toList();
    }

    /**
     * Moves a bullet, which explodes once it touches someone. Every computer shows that, but only
     * its owner's decides whom it hurts.
     */
    private void fly(Bullet bullet, Collection<InteractiveEntity> entities) {
        if (bullet.isOver()) {
            return; // Struck down this tick, before its turn to fly.
        }
        bullet.tick();
        leaveTrail(bullet);
        if (bullet.isCaught()) {
            showCatch(bullet);
            return;
        }
        // Bullets fly: they reach those in the air too, but not those under the ground.
        List<InteractiveEntity> targets = entities.stream()
                .filter(target -> target.getAltitude() != Altitude.UNDERGROUND)
                .filter(target -> Hostility.canHurt(bullet.getOwner(), target))
                .toList();
        if (bullet.explodesNow()) {
            burst(bullet);
            if (bullet.getOwner().isLocal()) {
                commands.addAll(bullet.explode(targets));
            }
            return;
        }
        // Every computer sees the same bullets fly, so each strikes them down for itself.
        bullets.stream()
                .filter(other -> other != bullet && !other.isOver()
                        && Hostility.canHurt(bullet.getOwner(), other.getOwner())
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
                    .min(Comparator.comparingDouble(target -> {
                        Rectangle2D body = target.getSeenBox();
                        return Math.hypot(body.getCenterX() - from[0],
                                body.getCenterY() - from[1]);
                    }))
                    .orElseThrow();
            List<HitCommand> hits = bullet.stickInto(hit);
            sounds.play(bullet.getHitSound(), Skin.DEFAULT, bullet);
            if (bullet.getOwner().isLocal()) {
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
            sounds.play(bullet.getType().getExplosionSound(), Skin.DEFAULT, bullet);
            for (InteractiveEntity hit : touched) {
                Rectangle2D body = hit.getSeenBox();
                showExplosion(bullet, body.getCenterX(), body.getCenterY());
            }
        } else {
            bullet.end();
            showExplosion(bullet);
        }
        if (bullet.getOwner().isLocal()) {
            commands.addAll(bullet.explode(bullet.pierces() ? touched : targets));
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
    private void showCatch(Bullet bullet) {
        sounds.play(Sound.SPEAR_CATCH, Skin.DEFAULT, bullet.getOwner());
        Texture burst = CATCH_TEXTURES.get(bullet.getType());
        if (burst != null) {
            Rectangle2D body = bullet.getOwner().getSeenBox();
            InteractiveSystem.show(new Effect(burst.copy(), body.getCenterX(), body.getCenterY()));
        }
    }

    /** Makes a bullet vanish, as it is seen and heard to explode. */
    private void burst(Bullet bullet) {
        bullet.end();
        showExplosion(bullet);
    }

    /** Shows and sounds a bullet exploding where it is. */
    private void showExplosion(Bullet bullet) {
        sounds.play(bullet.getType().getExplosionSound(), Skin.DEFAULT, bullet);
        double[] location = bullet.getLocation();
        showExplosion(bullet, location[0], location[1]);
    }

    /** Shows a bullet exploding, or hitting someone, at a place. */
    private void showExplosion(Bullet bullet, double x, double y) {
        InteractiveSystem.show(new Effect(EXPLOSION_TEXTURES.get(bullet.getType()).copy(), x, y));
    }

    /** Summons a bullet, for its owner, if they are here. */
    void summon(SummonCommand summon, Collection<InteractiveEntity> entities) {
        find(summon.ownerId(), entities).forEach(owner -> summon(owner, summon, entities));
    }

    private void summon(
            InteractiveEntity owner, SummonCommand summon, Collection<InteractiveEntity> entities) {
        Texture texture = summon.bullet()
                .pick(BULLET_TEXTURES.get(summon.bullet()), summon.directionX(), summon.directionY())
                .copy();
        Bullet bullet = summon.bullet().create(
                texture, owner, summon.x(), summon.y(),
                summon.directionX(), summon.directionY(), summon.range());
        if (summon.targetId() != null) {
            find(summon.targetId(), entities).forEach(bullet::homeIn);
        }
        Texture resting = RESTING_TEXTURES.get(summon.bullet());
        if (resting != null) {
            bullet.setRestingTexture(resting.copy());
        }
        bullets.add(bullet);
    }

    /**
     * Makes a bullet struck down vanish: the nearest of its owner's to where it was struck, which
     * may have flown on since. It is gone already on the computer of whoever struck it.
     */
    void cut(CutCommand cut) {
        bullets.stream()
                .filter(bullet -> !bullet.isOver()
                        && bullet.getOwner().getId().equals(cut.ownerId()))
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
        return List.copyOf(bullets);
    }

    /** Forgets every bullet and what they did. */
    void clear() {
        bullets.clear();
        commands.clear();
    }
}
