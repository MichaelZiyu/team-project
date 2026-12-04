package game.interactor.gameModel.entities.robots;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.data.TextureFactory;
import game.interactor.gameModel.entities.Entity;
import game.interactor.gameModel.entities.Player;
import game.interactor.gameModel.systems.InteractiveSystem;
import game.interactor.gameModel.weather.Ground;
import game.interactor.outputData.commands.HitCommand;
import game.settings.GameSettings;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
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
    friend.setCollidable(false);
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
    player.setCollidable(false);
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

  /** Runs the generator through a number of attempts, returning what each generated. */
  private List<List<Mob>> attempts(int count, List<Entity> around, boolean night) {
    List<Entity> entities = new ArrayList<>(around);
    entities.add(player);
    List<List<Mob>> groups = new ArrayList<>();
    for (int i = 0; i < count; i++) {
      List<Mob> group = new ArrayList<>();
      for (int tick = 0; tick < GameSettings.MOB_SPAWN_INTERVAL; tick++) {
        group.addAll(MobGenerator.tick(entities, night, new TextureFactory()));
      }
      groups.add(group);
    }
    return groups;
  }

  @Test
  void mobsAreGeneratedInGroupsAroundThePlayer() {
    player.setLocation(5000, -3000);
    for (List<Mob> group : attempts(100, List.of(), true)) {
      assertTrue(group.size() >= 3 && group.size() <= 5, "with no mobs around, always a group");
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
  void eachKindOfMobIsGeneratedAsOftenAsItsShare() {
    List<Mob> mobs = attempts(2000, List.of(), true).stream().flatMap(List::stream).toList();
    long creepers = mobs.stream().filter(Creeper.class::isInstance).count();
    double expected = GameSettings.CREEPER_SPAWN_SHARE
        / (GameSettings.CREEPER_SPAWN_SHARE + GameSettings.ZOMBIE_SPAWN_SHARE);
    assertEquals(expected, (double) creepers / mobs.size(), 0.04);
  }

  @Test
  void theMoreMobsThereAreTheFewerAreGenerated() {
    List<Entity> crowd = new ArrayList<>();
    for (int i = 0; i < 50; i++) {
      crowd.add(zombieAt(100, 100));
    }
    long generated = attempts(500, crowd, true).stream().mapToLong(List::size).sum();
    assertTrue(generated < 150, "about a group for every fifty attempts: " + generated);
  }

  @Test
  void noMobsAreGeneratedByDayOrWhileThePlayerIsInACave() {
    assertTrue(attempts(100, List.of(), false).stream().allMatch(List::isEmpty));
    player.setCollidable(false);
    assertTrue(attempts(100, List.of(), true).stream().allMatch(List::isEmpty));
  }
}
