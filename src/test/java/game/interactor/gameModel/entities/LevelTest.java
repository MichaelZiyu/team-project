package game.interactor.gamemodel.entities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.data.TextureFactory;
import game.interactor.gamemodel.Skin;
import game.interactor.gamemodel.Sound;
import game.interactor.gamemodel.entities.robots.Zombie;
import game.interactor.gamemodel.systems.InteractiveSystem;
import game.interactor.gamemodel.weather.Ground;
import game.interactor.outputdata.commands.HitCommand;
import game.interactor.outputdata.commands.SoundCommand;
import game.settings.GameSettings;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Gaining experience by killing, and what a new level brings. */
class LevelTest {

  private Player player;

  @BeforeEach
  void startAtLevelZero() {
    InteractiveSystem.reset();
    InteractiveSystem.loadTexture(new TextureFactory());
    player = new Player("me", new TextureFactory());
    player.loadTexture();
    player.takeStartingItems();
    assertProgress(0, 0);
  }

  @AfterEach
  void forgetEveryone() {
    InteractiveSystem.reset();
  }

  private void assertProgress(int level, int exp) {
    assertEquals(level, player.getStats().getLevel());
    assertEquals(exp, player.getStats().getExp());
  }

  private void run(int ticks) {
    for (int i = 0; i < ticks; i++) {
      InteractiveSystem.execute(InteractiveSystem.getCommands());
      player.tick();
      InteractiveSystem.tick();
    }
  }

  private void hit(String target, String attacker, int damage) {
    InteractiveSystem.execute(List.of(new HitCommand(target, attacker, damage, 50, 0, false)));
  }

  @Test
  void killGivesAsMuchExperienceAsTheTargetsMaximumHpOnce() {
    Zombie zombie = new Zombie("zombie", new TextureFactory());
    zombie.setGround(Ground.FLAT);
    hit("zombie", "me", GameSettings.ZOMBIE_HP - 1);
    run(2);
    assertProgress(0, 0);
    hit("zombie", "me", 9);
    hit("zombie", "me", 9); // Dead already.
    run(3);
    assertProgress(0, GameSettings.ZOMBIE_HP);
  }

  @Test
  void whatIsLeftOfTheExperienceCountsForTheNextLevel() {
    player.gainExp(14);
    player.gainExp(7);
    assertProgress(1, 1);
    player.respawn();
    assertProgress(1, 1);
  }

  @Test
  void levelComesWithPotionInTheFirstSlotEvenIfNoneAreLeft() {
    player.gainExp(GameSettings.MAX_EXP);
    assertEquals(GameSettings.STARTING_POTIONS + 1, player.getInventory().getStack(0).count());
    player.getInventory().remove(0, 99);
    player.gainExp(GameSettings.MAX_EXP);
    assertEquals("potion", player.getInventory().getStack(0).item());
    assertEquals(1, player.getInventory().getStack(0).count());
  }

  @Test
  void newLevelIsShownAndHeardAndNothingHurtsUntilWellAfterwards() {
    player.gainExp(GameSettings.MAX_EXP);
    assertEquals("levelup", player.getStateMachine().getAnimationName());
    InteractiveSystem.tick();
    assertTrue(InteractiveSystem.getCommands()
        .contains(new SoundCommand(Sound.LEVEL_UP, Skin.DEFAULT, 0, 0)));
    int held = 0;
    while (player.getStateMachine().isBusy()) {
      hit("me", "zombie", 9);
      run(1);
      held++;
    }
    assertTrue(held < 60, "held still for " + held);
    run(GameSettings.INVINCIBLE_TICKS - held - 10);
    hit("me", "zombie", 9);
    run(1);
    assertEquals(GameSettings.PLAYER_HP, player.getStats().getHp());
    assertEquals(0, player.getLocation()[0], "nor knocks them back");

    run(20);
    assertFalse(player.isInvincible());
    hit("me", "zombie", 9);
    assertEquals(GameSettings.PLAYER_HP - (9 - GameSettings.PLAYER_DEFENSE),
        player.getStats().getHp());
  }
}
