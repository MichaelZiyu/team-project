package game.interactor.gameModel.entities.robots;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.data.TextureFactory;
import game.interactor.gameModel.entities.Entity;
import game.interactor.gameModel.entities.Player;
import game.interactor.gameModel.systems.InteractiveSystem;
import game.interactor.gameModel.terrain.Biome;
import game.interactor.gameModel.terrain.Terrain;
import game.interactor.gameModel.weather.Ground;
import game.interactor.outputData.commands.HitCommand;
import game.interactor.gameModel.core.GameSettings;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MobTest {

  private Player player;

  @BeforeEach
  void startWithOnlyThePlayer() {
    InteractiveSystem.reset();
    player = new Player("me", new TextureFactory());
  }

  @AfterEach
  void forgetEveryone() {
    InteractiveSystem.reset();
  }

  private static Zombie zombieAt(double x, double y) {
    Zombie zombie = new Zombie("zombie at " + x + ", " + y, new TextureFactory());
    zombie.setLocation(x, y);
    return zombie;
  }

  private static void run(int ticks, Entity... entities) {
    for (int i = 0; i < ticks; i++) {
      for (Entity entity : entities) {
        entity.tick();
      }
      InteractiveSystem.tick();
      // As the game does without a server.
      InteractiveSystem.execute(InteractiveSystem.getCommands());
    }
  }

  @Test
  void aZombieFollowsThePlayerOnlyWithinItsSight() {
    Zombie near = zombieAt(GameSettings.ZOMBIE_SIGHT_RANGE - 1, 0);
    Zombie far = zombieAt(0, GameSettings.ZOMBIE_SIGHT_RANGE + 200);
    run(60, player, near, far);
    double walked = GameSettings.ZOMBIE_SIGHT_RANGE - 1 - near.getLocation()[0];
    assertTrue(walked > 50 * GameSettings.ZOMBIE_WALKING_SPEED, "walked " + walked);
    assertTrue(walked <= 60 * GameSettings.ZOMBIE_WALKING_SPEED, "at its own speed");
    assertTrue(far.distanceTo(player) > GameSettings.ZOMBIE_SIGHT_RANGE, "it only wanders");
  }

  @Test
  void aMobWithNothingToDoWalksAboutAndRests() {
    player.setLocation(1e6, 0);
    Creeper creeper = new Creeper("creeper", new TextureFactory());
    for (Mob mob : List.of(zombieAt(0, 0), creeper)) {
      Set<String> seen = new HashSet<>();
      int resting = 0;
      for (int i = 0; i < 10000; i++) {
        run(1, mob);
        String animation = mob.getStateMachine().getAnimationName();
        seen.add(animation);
        resting += animation.equals("rest") ? 1 : 0;
      }
      assertTrue(seen.size() >= 4, "many ways: " + seen);
      assertTrue(resting > 3000 && resting < 9000, "rests for " + resting);
    }
  }

  @Test
  void aZombieAttacksFromEverySideButWaitsBetweenAttacks() {
    for (double[] place : new double[][] {{60, 0}, {-60, 0}, {0, 60}, {0, -60}, {44, 44}}) {
      startWithOnlyThePlayer();
      Zombie zombie = zombieAt(place[0], place[1]);
      run(10, player, zombie);
      assertEquals(GameSettings.PLAYER_HP - 1, player.getStats().getHp());
      run(GameSettings.ZOMBIE_ATTACK_COOLDOWN - 10, player, zombie);
      assertEquals(GameSettings.PLAYER_HP - 1, player.getStats().getHp(), "still waiting");
      run(10, player, zombie);
      assertEquals(GameSettings.PLAYER_HP - 2, player.getStats().getHp());
    }
  }

  @Test
  void aZombieFollowsTheNearestPlayerWhoeverTheyAre() {
    Player friend = new Player("friend", new TextureFactory());
    friend.follow(400, 0);
    Zombie zombie = zombieAt(250, 0);
    run(10, player, friend, zombie);
    assertTrue(zombie.getLocation()[0] > 250, "towards the friend");
    InteractiveSystem.unregister(friend); // Gone into a cave.
    run(20, player, friend, zombie);
    assertTrue(zombie.getLocation()[0] < 250, "the friend is out of reach");
  }

  @Test
  void aZombieAnotherComputerDecidesAboutDoesNotActHere() {
    Zombie zombie = zombieAt(0, 0);
    zombie.follow(60, 0);
    run(GameSettings.ZOMBIE_ATTACK_COOLDOWN, player, zombie);
    assertArrayEquals(new double[] {60, 0}, zombie.getLocation());
    assertEquals(GameSettings.PLAYER_HP, player.getStats().getHp());
  }

  /** Level 0 left of x = 64, the given level from there on. */
  private static Ground stepUpTo(int level) {
    return (blockX, blockY) -> blockX >= 1 ? level : 0;
  }

  @Test
  void aZombieJumpsOntoATerraceInItsWay() {
    player.setLocation(400, 0);
    Zombie zombie = zombieAt(0, 0);
    zombie.setGround(stepUpTo(1));
    run(120, player, zombie);
    assertTrue(zombie.getLocation()[0] > 100, "walked on: " + zombie.getLocation()[0]);
    assertEquals(32, zombie.getElevation());
  }

  @Test
  void aZombieJumpsOntoATerraceWhicheverWayItWalks() {
    for (double[] place : new double[][] {{400, 0}, {-400, 0}, {0, 400}, {0, -400}, {300, 300}}) {
      startWithOnlyThePlayer();
      player.setLocation(place[0], place[1]);
      Zombie zombie = zombieAt(0, 0);
      // A single low block, around the start.
      zombie.setGround((blockX, blockY) ->
          blockX >= -1 && blockX <= 0 && blockY >= -1 && blockY <= 0 ? 0 : 1);
      run(120, player, zombie);
      assertEquals(32, zombie.getElevation(), "towards " + place[0] + ", " + place[1]);
    }
  }

  @Test
  void aTerraceTooHighToClimbStopsAZombieWithoutAJump() {
    player.setLocation(400, 0);
    Zombie zombie = zombieAt(0, 0);
    zombie.setGround(stepUpTo(2));
    for (int i = 0; i < 120; i++) {
      run(1, player, zombie);
      assertEquals(0, zombie.getElevation());
    }
    // Its side, not its middle, stops at the terrace's edge, x = 64.
    double edge = 64 - GameSettings.ZOMBIE_WIDTH / 2.0;
    assertTrue(zombie.getLocation()[0] <= edge + 1e-9);
    assertTrue(zombie.getLocation()[0] > edge - 4, "up against it");
  }

  /** Flat ground, water from the given tile on to the right. */
  private record WaterFrom(int column) implements Ground {
    @Override
    public int heightAt(int blockX, int blockY) {
      return 0;
    }

    @Override
    public boolean isWater(int blockX, int blockY) {
      return blockX >= column;
    }
  }

  @Test
  void waterStopsAZombieAtItsEdgeLikeAWallWithoutAJump() {
    player.setLocation(400, 0);
    player.setGround(new WaterFrom(1));
    Zombie zombie = zombieAt(0, 0);
    zombie.setGround(new WaterFrom(1));
    for (int i = 0; i < 120; i++) {
      run(1, player, zombie);
      assertEquals(0, zombie.getElevation(), "no jump at water");
      assertFalse(zombie.isInWater());
    }
    double edge = 64 - GameSettings.ZOMBIE_WIDTH / 2.0;
    assertTrue(zombie.getLocation()[0] <= edge + 1e-9);
    assertTrue(zombie.getLocation()[0] > edge - 4, "up against it");
  }

  @Test
  void aZombieInWaterCannotMoveButStillAttacks() {
    Zombie far = zombieAt(200, 0);
    Zombie near = zombieAt(60, 0);
    for (Entity entity : List.of(player, far, near)) {
      entity.setGround(new WaterFrom(-100));
    }
    run(10, player, far, near);
    assertArrayEquals(new double[] {200, 0}, far.getLocation(), "it cannot walk on");
    assertEquals(GameSettings.PLAYER_HP - 1, player.getStats().getHp(), "but it can still hit");
  }

  @Test
  void aHitCannotKnockAZombieIntoWater() {
    Zombie zombie = zombieAt(0, 0);
    zombie.setGround(new WaterFrom(1));
    zombie.knockBack(500, 0);
    for (int i = 0; i < 60; i++) {
      zombie.getStateMachine().resetMovement();
      zombie.tick();
    }
    assertTrue(zombie.getLocation()[0] <= 64 - GameSettings.ZOMBIE_WIDTH / 2.0 + 1e-9);
  }

  @Test
  void aZombieDoesNotJumpWhereNothingIsInItsWay() {
    player.setLocation(400, 0);
    Zombie zombie = zombieAt(0, 0);
    zombie.setGround(Ground.FLAT);
    for (int i = 0; i < 120; i++) {
      run(1, player, zombie);
      assertEquals(0, zombie.getElevation());
    }
  }

  @Test
  void aZombieAnotherComputerDecidesAboutJumpsOnlyWhenItSaysSo() {
    player.setLocation(400, 0);
    Zombie zombie = zombieAt(0, 0);
    zombie.setGround(stepUpTo(1));
    // Up against the terrace, its side at the edge.
    zombie.follow(64 - GameSettings.ZOMBIE_WIDTH / 2.0 - 1, 0);
    zombie.show("moveright");
    for (int i = 0; i < 60; i++) {
      run(1, player, zombie);
      assertEquals(0, zombie.getElevation(), "it does not decide to jump here");
    }
    zombie.followElevation(20.0);
    run(1, player, zombie);
    assertEquals(20, zombie.getElevation());
    zombie.followElevation(null);
    run(30, player, zombie);
    assertEquals(0, zombie.getElevation());
  }

  @Test
  void zombiesLeaveAPlayerInACaveAlone() {
    Zombie zombie = zombieAt(60, 0);
    InteractiveSystem.unregister(player); // Gone into a cave.
    run(120, player, zombie);
    assertEquals(GameSettings.PLAYER_HP, player.getStats().getHp());
  }

  @Test
  void anAttackHurtsOnlyTheNearestAheadAndInReach() {
    player.getStateMachine().startMovingRight();
    player.getStateMachine().stopMovingRight();
    Zombie ahead = zombieAt(70, 0);
    Zombie behind = zombieAt(-50, 0);
    Zombie alsoAhead = zombieAt(80, 10);
    player.attack();
    InteractiveSystem.tick();
    assertEquals(GameSettings.ZOMBIE_HP, ahead.getStats().getHp(), "only once told");
    InteractiveSystem.execute(InteractiveSystem.getCommands());
    assertEquals(GameSettings.ZOMBIE_HP - 1, ahead.getStats().getHp());
    assertEquals(GameSettings.ZOMBIE_HP, alsoAhead.getStats().getHp());
    assertEquals(GameSettings.ZOMBIE_HP, behind.getStats().getHp());
  }

  @Test
  void anAttackOnAnotherPlayerIsTheirComputersToDecide() {
    player.getStateMachine().startMovingRight();
    player.getStateMachine().stopMovingRight();
    Player friend = new Player("friend", new TextureFactory());
    friend.follow(70, 0);
    player.attack();
    InteractiveSystem.tick();
    assertEquals(
        List.of(new HitCommand("friend", "me", 1, GameSettings.PLAYER_KNOCKBACK, 0, false)),
        InteractiveSystem.getCommands().stream().filter(HitCommand.class::isInstance).toList());
    InteractiveSystem.execute(InteractiveSystem.getCommands());
    assertEquals(GameSettings.PLAYER_HP, friend.getStats().getHp());
  }

  @Test
  void aHitKnocksAZombieBackTheWayThePlayerAttacks() {
    player.getStateMachine().startMovingForward();
    player.getStateMachine().stopMovingForward();
    Zombie zombie = zombieAt(-30, 100);
    player.attack();
    InteractiveSystem.tick();
    InteractiveSystem.execute(InteractiveSystem.getCommands());
    InteractiveSystem.tick(); // The physics system's turn.
    // Without more of the system's ticks, the zombie does not walk back.
    for (int i = 0; i < 60; i++) {
      zombie.getStateMachine().resetMovement();
      zombie.tick();
    }
    assertEquals(100 + GameSettings.PLAYER_KNOCKBACK, zombie.getLocation()[1], 0.1);
    assertEquals(-30, zombie.getLocation()[0], 0.1);
  }

  /** Runs the generator through a number of attempts on mountains. */
  private List<List<Mob>> attempts(int count, List<Entity> around, boolean night) {
    return attempts(count, around, night, new OneBiomeTerrain(Biome.MOUNTAINS));
  }

  /** Runs the generator through a number of attempts, returning what each generated. */
  private List<List<Mob>> attempts(
      int count, List<Entity> around, boolean night, Terrain terrain) {
    List<Entity> entities = new ArrayList<>(around);
    entities.add(player);
    List<List<Mob>> groups = new ArrayList<>();
    MobGenerator generator = new MobGenerator();
    for (int i = 0; i < count; i++) {
      List<Mob> group = new ArrayList<>();
      for (int tick = 0; tick < GameSettings.MOB_SPAWN_INTERVAL; tick++) {
        group.addAll(generator.tick(entities, night, terrain, new TextureFactory()));
      }
      groups.add(group);
    }
    return groups;
  }

  @Test
  void mobsAreGeneratedInGroupsAroundThePlayer() {
    player.setLocation(5000, -3000);
    for (List<Mob> group : attempts(100, List.of(), true)) {
      assertTrue(group.size() >= 1 && group.size() <= 5, "with no mobs around, always a group");
      assertEquals(1, group.stream().map(Object::getClass).distinct().count(), "of one kind");
      if (group.getFirst() instanceof Zombie) {
        assertTrue(group.size() >= 3, "zombies come in numbers");
      } else if (group.getFirst() instanceof Creeper) {
        assertTrue(group.size() <= 3, "creepers come one to three");
      } else {
        assertEquals(1, group.size(), "golems and mages come alone");
      }
      for (Mob mob : group) {
        double[] at = mob.getLocation();
        double distance = Math.hypot(at[0] - 5000, at[1] + 3000);
        assertTrue(distance >= GameSettings.MOB_SPAWN_MIN_DISTANCE - 1e-6);
        assertTrue(distance <= GameSettings.SIMULATION_DISTANCE + 1e-6);
        assertArrayEquals(group.get(0).getLocation(), at, "one place for the group");
      }
    }
  }

  @Test
  void batsComeOneOrTwoAtATime() {
    player.setLocation(5000, -3000);
    List<List<Mob>> bats = attempts(300, List.of(), true, new OneBiomeTerrain(Biome.DESERT))
        .stream().filter(group -> !group.isEmpty() && group.getFirst() instanceof Bat).toList();
    assertFalse(bats.isEmpty());
    assertTrue(bats.stream().allMatch(group -> group.size() <= 2), "never more than two");
    assertTrue(bats.stream().anyMatch(group -> group.size() == 1), "sometimes alone");
  }

  @Test
  void asManyOfEachKindAreSeenAsItsShareSaysWhateverItsGroups() {
    List<Mob> mobs = attempts(3000, List.of(), true).stream().flatMap(List::stream).toList();
    double all = GameSettings.MOUNTAINS_CREEPER_SPAWN_SHARE
        + GameSettings.MOUNTAINS_ZOMBIE_SPAWN_SHARE
        + GameSettings.GOLEM_SPAWN_SHARE + GameSettings.SHADOW_MAGE_SPAWN_SHARE;
    long creepers = mobs.stream().filter(Creeper.class::isInstance).count();
    long mages = mobs.stream().filter(ShadowMage.class::isInstance).count();
    assertEquals(GameSettings.MOUNTAINS_CREEPER_SPAWN_SHARE / all,
        (double) creepers / mobs.size(), 0.04);
    assertEquals(GameSettings.SHADOW_MAGE_SPAWN_SHARE / all, (double) mages / mobs.size(), 0.03,
        "a mage comes alone, yet is seen as often as her share");
  }

  @Test
  void eachBiomeHasItsOwnMobs() {
    Map<Biome, Set<Class<?>>> expected = Map.of(
        Biome.PLAINS, Set.of(Zombie.class, Creeper.class, LaserSniper.class, Slime.class),
        Biome.DESERT, Set.of(Zombie.class, FissionBeast.class, Bat.class, Sandworm.class),
        Biome.MOUNTAINS, Set.of(Zombie.class, Creeper.class, Golem.class, ShadowMage.class));
    expected.forEach((biome, kinds) -> {
      Set<Class<?>> seen = new HashSet<>();
      attempts(400, List.of(), true, new OneBiomeTerrain(biome))
          .forEach(group -> group.forEach(mob -> seen.add(mob.getClass())));
      assertEquals(kinds, seen, biome.name());
    });
  }

  @Test
  void noMobsAreGeneratedOnWaterNorInCaves() {
    assertTrue(attempts(50, List.of(), true, new OneBiomeTerrain(Biome.PLAINS, 0))
        .stream().allMatch(List::isEmpty));
    assertTrue(attempts(50, List.of(), true, new OneBiomeTerrain(Biome.CAVE))
        .stream().allMatch(List::isEmpty));
  }

  @Test
  void attemptsAlwaysGenerateUntilHalfTheCapThenLessAndNeverAtIt() {
    assertEquals(1, MobGenerator.spawnChance(0));
    assertEquals(1, MobGenerator.spawnChance(GameSettings.MOB_CAP / 2));
    double before = 1;
    for (int around = GameSettings.MOB_CAP / 2 + 1; around <= GameSettings.MOB_CAP; around++) {
      assertTrue(MobGenerator.spawnChance(around) < before, "at " + around);
      before = MobGenerator.spawnChance(around);
    }
    assertEquals(0, MobGenerator.spawnChance(GameSettings.MOB_CAP));
    assertEquals(0, MobGenerator.spawnChance(GameSettings.MOB_CAP + 10));

    List<Entity> crowd = new ArrayList<>();
    for (int i = 0; i < GameSettings.MOB_CAP; i++) {
      crowd.add(zombieAt(100, 100));
    }
    assertTrue(attempts(200, crowd, true).stream().allMatch(List::isEmpty), "none at the cap");
  }

  @Test
  void aKindOfWhichTooManyAreAroundIsGeneratedLessSoOthersCome() {
    List<Entity> zombies = new ArrayList<>();
    for (int i = 0; i < 6; i++) {
      zombies.add(zombieAt(100, 100));
    }
    List<Mob> mobs = attempts(3000, zombies, true).stream().flatMap(List::stream).toList();
    double share = (double) mobs.stream().filter(Zombie.class::isInstance).count() / mobs.size();
    double usual = GameSettings.MOUNTAINS_ZOMBIE_SPAWN_SHARE / 100;
    assertTrue(share < 0.7 * usual, "fewer zombies than their share: " + share);
  }

  @Test
  void noMobsAreGeneratedByDayOrWhileThePlayerIsInACave() {
    assertTrue(attempts(100, List.of(), false).stream().allMatch(List::isEmpty));
    InteractiveSystem.unregister(player); // Gone into a cave.
    assertTrue(attempts(100, List.of(), true).stream().allMatch(List::isEmpty));
  }

  @Test
  void mobsFarFromEveryPlayerAreLetGo() {
    Zombie near = zombieAt(GameSettings.MOB_DESPAWN_DISTANCE - 100, 0);
    Zombie far = zombieAt(GameSettings.MOB_DESPAWN_DISTANCE + 100, 0);
    List<Entity> world = new ArrayList<>(List.of(player, near, far));
    assertEquals(List.of(far), new MobGenerator().strays(world));

    Player other = new Player("other", new TextureFactory());
    other.setLocation(GameSettings.MOB_DESPAWN_DISTANCE + 100, 0);
    world.add(other);
    assertTrue(new MobGenerator().strays(world).isEmpty(), "near another player");
  }

  @Test
  void noMobIsLetGoWhileAPlayerIsInACave() {
    Zombie far = zombieAt(GameSettings.MOB_DESPAWN_DISTANCE + 100, 0);
    InteractiveSystem.unregister(player); // Gone into a cave.
    assertTrue(new MobGenerator().strays(List.of(player, far)).isEmpty());
  }
}
