package game.interactor.gamemodel.systems;

import game.data.LoadTextureBoundary;
import game.interactor.gamemodel.Effect;
import game.interactor.gamemodel.Skin;
import game.interactor.gamemodel.Sound;
import game.interactor.gamemodel.Texture;
import game.interactor.gamemodel.bullets.Bullet;
import game.interactor.gamemodel.bullets.BulletType;
import game.interactor.gamemodel.bullets.Trail;
import game.interactor.gamemodel.entitystates.StatusType;
import game.interactor.gamemodel.systems.systemboundaries.Altitude;
import game.interactor.gamemodel.systems.systemboundaries.Grabber;
import game.interactor.gamemodel.systems.systemboundaries.InteractiveEntity;
import game.interactor.gamemodel.systems.systemboundaries.PhysicsCommand;
import game.interactor.interactions.Attack;
import game.interactor.interactions.Interaction;
import game.interactor.outputdata.commands.CutCommand;
import game.interactor.outputdata.commands.GrabCommand;
import game.interactor.outputdata.commands.HitCommand;
import game.interactor.outputdata.commands.KillCommand;
import game.interactor.outputdata.commands.PlaceCommand;
import game.interactor.outputdata.commands.SoundCommand;
import game.interactor.outputdata.commands.StatusCommand;
import game.settings.GameSettings;
import game.interactor.outputdata.commands.SummonCommand;
import game.interactor.outputdata.commands.SystemCommand;
import java.awt.geom.Rectangle2D;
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
  private static final Map<BulletType, Texture[]> BULLET_TEXTURES =
      new EnumMap<>(BulletType.class);

  /** Every kind of bullet's explosion, which each explosion gets a copy of. */
  private static final Map<BulletType, Texture> EXPLOSION_TEXTURES =
      new EnumMap<>(BulletType.class);

  /** The trails of the kinds of bullets that leave one, each of the ways they may go. */
  private static final Map<BulletType, Trail> TRAILS =
      new EnumMap<>(BulletType.class);

  /** The bursts of the kinds of bullets that are caught back. */
  private static final Map<BulletType, Texture> CATCH_TEXTURES =
      new EnumMap<>(BulletType.class);

  /** How the kinds of bullets that look otherwise at rest look then. */
  private static final Map<BulletType, Texture> RESTING_TEXTURES =
      new EnumMap<>(BulletType.class);

  /** How far a bullet struck down may have flown on, on another computer, in pixels. */
  private static final double CUT_REACH = 128;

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
        .filter(target -> attack.reaches(target.getAltitude()))
        .filter(target -> attack.hurtsEveryone()
            ? canReach(attacker, target)
            : canHurt(attacker, target))
        .toList();
    List<Bullet> flyingAtIt = bullets.stream()
        .filter(bullet -> !bullet.isOver() && canHurt(bullet.getOwner(), attacker))
        .toList();
    List<? extends SystemCommand> done =
        attack.hit(attacker, interaction.direction(), targets, flyingAtIt);
    for (SystemCommand command : done) {
      if (command instanceof CutCommand cut) {
        cut(cut); // At once here, before the bullet flies on; the others are told.
      }
    }
    commands.addAll(done);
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
        .filter(target -> canHurt(bullet.getOwner(), target))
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
            && canHurt(bullet.getOwner(), other.getOwner())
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

  /** Returns those alive it may hurt within a distance, in pixels, the nearest first. */
  List<InteractiveEntity> findEnemies(
      InteractiveEntity entity, double distance, Collection<InteractiveEntity> entities) {
    return entities.stream()
        .filter(other -> canHurt(entity, other) && other.getStats().getHp() > 0)
        .filter(other -> other.getAltitude() != Altitude.UNDERGROUND)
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
            .forEach(target -> target.addStatus(given.status().create(given.ticks())));
        case SummonCommand summon -> find(summon.ownerId(), entities)
            .forEach(owner -> summon(owner, summon, entities));
        case CutCommand cut -> cut(cut);
        case SoundCommand made ->
            sounds.play(made.sound(), made.skin(), made.x(), made.y());
        case GrabCommand grab -> settle(grab, entities);
        case PlaceCommand placed -> {
          // Fixtures are put in the world by the fixture system.
        }
      }
    }
  }

  private static List<InteractiveEntity> find(
      String id, Collection<InteractiveEntity> entities) {
    return entities.stream().filter(entity -> entity.getId().equals(id)).toList();
  }

  /**
   * Hurts and knocks back an entity this computer decides about, if it is in reach, as much as
   * it does not resist. One that parries is left alone, and its attacker stunned instead. Its
   * attacker is told if it dies.
   */
  private void takeHit(InteractiveEntity target, HitCommand hit) {
    if (!target.isLocal() || !target.isCollidable()) {
      return;
    }
    if (target.isParrying()) {
      parry(target, hit.attackerId());
      return;
    }
    if (target.isInvincible()) {
      return;
    }
    boolean blocked = target.isBlocking();
    boolean wasAlive = target.getStats().getHp() > 0;
    target.takeDamage(hit.type().against(
        hit.damage(), target.getDefense(), target.getMagicResist()));
    if (wasAlive && target.getStats().getHp() == 0) {
      announce(new KillCommand(hit.attackerId(), target.getKillExp()));
    }
    if (hit.inflicts() != null && !blocked) {
      target.giveStatus(hit.inflicts(), hit.inflictTicks());
    }
    physics.submit(new PhysicsCommand(
        target, hit.knockbackX(), hit.knockbackY(), hit.launch()));
  }

  /** The target turns an attack back: nothing happens to them, and their attacker is stunned. */
  private void parry(InteractiveEntity target, String attackerId) {
    target.makeSound(Sound.PARRY);
    announce(new StatusCommand(StatusType.STUN, attackerId, GameSettings.PARRY_STUN_TICKS));
    target.parried();
  }

  /**
   * Carries out a step of a grab on the computer that decides about the one it happens to: the
   * target's decides whether the grab holds them, or they parry it, or a raised shield keeps it
   * off; the holder's, that it holds
   * on, or is thrown off.
   */
  private void settle(GrabCommand grab, Collection<InteractiveEntity> entities) {
    List<InteractiveEntity> holders = find(grab.holderId(), entities);
    List<InteractiveEntity> targets = find(grab.targetId(), entities);
    if (holders.isEmpty() || targets.isEmpty()) {
      return;
    }
    InteractiveEntity holder = holders.getFirst();
    InteractiveEntity target = targets.getFirst();
    switch (grab.phase()) {
      case ATTEMPT -> {
        if (!target.isLocal() || !target.isCollidable() || target.isGrabbed()) {
          return;
        }
        if (target.isParrying()) {
          parry(target, grab.holderId());
        } else if (target.isBlocking()) {
          target.makeSound(Sound.BLOCK); // A raised shield keeps the grab off.
        } else if (!target.isInvincible()) {
          target.grabbedBy(holder, grab.grab());
          announce(grab.at(GrabCommand.Phase.CAUGHT));
        }
      }
      case CAUGHT -> {
        if (holder.isLocal() && holder instanceof Grabber grabber) {
          grabber.hold(target);
        }
      }
      case ESCAPED -> {
        if (holder.isLocal() && holder instanceof Grabber grabber) {
          grabber.loseHold(target);
        }
      }
    }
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
  private void cut(CutCommand cut) {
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

  /** Forgets everything not settled yet, and every bullet. */
  void clear() {
    interactions.clear();
    announced.clear();
    commands.clear();
    bullets.clear();
  }
}
