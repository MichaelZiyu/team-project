package game.interactor.gameModel.systems;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.data.TextureFactory;
import game.interactor.gameModel.Skin;
import game.interactor.gameModel.core.Sound;
import game.interactor.gameModel.entities.Player;
import game.interactor.gameModel.entities.robots.Creeper;
import game.interactor.gameModel.items.weapons.WeaponKind;
import game.interactor.gameModel.weather.Ground;
import game.interactor.outputData.RenderableData.SoundEvent;
import game.interactor.outputData.commands.HitCommand;
import game.interactor.gameModel.core.GameSettings;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ActionSoundTest {

  private Player player;
  private final Set<Long> heard = new HashSet<>();

  @BeforeEach
  void startWithThePlayer() {
    InteractiveSystem.reset();
    InteractiveSystem.loadTexture(new TextureFactory());
    player = new Player("me", new TextureFactory());
    player.loadTexture();
    player.setGround(Ground.FLAT);
    player.takeStartingItems();
  }

  @AfterEach
  void forgetEveryone() {
    InteractiveSystem.reset();
  }

  /** Runs the game, returning the sounds the player hears, each once, as the renderer plays them. */
  private List<String> listen(int ticks) {
    List<String> sounds = new ArrayList<>();
    for (int i = 0; i < ticks; i++) {
      InteractiveSystem.execute(InteractiveSystem.getCommands());
      player.tick();
      InteractiveSystem.tick();
      for (SoundEvent event : InteractiveSystem.getSoundEvents(player)) {
        if (heard.add(event.number())) {
          sounds.add(event.name());
        }
      }
    }
    return sounds;
  }

  private static List<String> files(Sound... sounds) {
    return List.of(sounds).stream().map(Sound::getFile).toList();
  }

  private static void hitPlayer() {
    InteractiveSystem.execute(List.of(new HitCommand("me", "someone", 1, 0, 0, false)));
  }

  @Test
  void everySoundHasItsFile() {
    for (String file : Sound.getFiles()) {
      assertNotNull(getClass().getResource("/sounds/" + file + ".wav"), file);
    }
  }

  @Test
  void everyItemSoundsWhenUsed() {
    // On the ground the hammer is charged as the key is held, and smashes as it is let go of.
    Sound[][] melee = {{Sound.SWORD}, {Sound.HAMMER_CHARGE, Sound.HAMMER}, {Sound.MOONLIGHT_SWORD}};
    for (int index = 0; index < melee.length; index++) {
      player.takeUp(WeaponKind.MELEE, index);
      player.attack();
      player.stopAttacking();
      assertEquals(files(melee[index]), listen(60));
    }
    player.useSlot(0);
    assertEquals(files(Sound.POTION), listen(60));
  }

  @Test
  void aHammerAlsoBreaksTheGroundWhenUsedInTheAir() {
    player.takeUp(WeaponKind.MELEE, 1);
    player.jump();
    player.attack();
    assertEquals(files(Sound.JUMP, Sound.HAMMER, Sound.HAMMER_SMASH), listen(5));
  }

  @Test
  void aSkinsHammerBreaksTheGroundOnlyInTheAirToo() {
    player.setSkin(Skin.CLAUDE);
    player.takeUp(WeaponKind.MELEE, 1);
    player.attack();
    player.stopAttacking();
    assertEquals(
        List.of(Sound.HAMMER_CHARGE.getFile(), Sound.HAMMER.getFile(Skin.CLAUDE)), listen(60));
    player.jump();
    player.attack();
    assertEquals(
        List.of(Sound.JUMP, Sound.HAMMER, Sound.HAMMER_SMASH).stream()
            .map(sound -> sound.getFile(Skin.CLAUDE)).toList(),
        listen(5));
  }

  @Test
  void aStaffSoundsAsItChargesIsChargedAndFires() {
    player.takeUp(WeaponKind.RANGED, 1);
    player.attack();
    assertEquals(files(Sound.STAFF_CHARGE), listen(GameSettings.STAFF_CHARGE_TICKS - 1));
    assertEquals(files(Sound.STAFF_CHARGED), listen(60));
    Player target = new Player("target", new TextureFactory());
    target.setLocation(0, -300); // The way a new player faces.
    player.stopAttacking();
    assertEquals(files(Sound.STAFF_FIRE, Sound.BULLET_EXPLODE, Sound.HURT), listen(60));
  }

  @Test
  void beingHitSoundsOfWoodBehindAShieldAndOfSteelWhenParried() {
    hitPlayer();
    assertEquals(files(Sound.HURT), listen(5));
    player.raiseShield();
    assertEquals(files(Sound.SHIELD), listen(5));
    hitPlayer();
    assertEquals(files(Sound.PARRY), listen(GameSettings.PARRY_REWARD_TICKS + 1));
    player.lowerShield();
    player.raiseShield();
    assertEquals(files(Sound.SHIELD), listen(GameSettings.PARRY_TICKS + 1));
    hitPlayer();
    assertEquals(files(Sound.BLOCK), listen(5));
  }

  @Test
  void stepsAreHeardWhileWalkingAndMoreOftenRunning() {
    assertTrue(listen(60).isEmpty(), "standing");
    player.startMovingRight();
    int walking = listen(120).size();
    player.startRunning();
    int running = listen(120).size();
    assertTrue(walking >= 5 && walking < running, walking + " and " + running);
    player.stopMovingRight();
    player.jump();
    assertEquals(files(Sound.JUMP), listen(60));
  }

  @Test
  void aCreeperHissesThenExplodes() {
    Creeper creeper = new Creeper("creeper", new TextureFactory());
    creeper.loadTexture();
    creeper.setLocation(150, 0);
    List<String> sounds = new ArrayList<>();
    for (int i = 0; i < 400; i++) {
      creeper.tick();
      sounds.addAll(listen(1));
    }
    sounds.remove(Sound.HURT.getFile());
    // Its steps, in whichever player's skin it wears.
    sounds.removeIf(sound -> sound.matches("actions/([a-z]+/)?step-[0-9]"));
    assertEquals(files(Sound.CREEPER_IGNITE, Sound.CREEPER_EXPLODE), sounds);
  }

  @Test
  void soundsFadeWithDistanceAndDoNotReachCaves() {
    Player other = new Player("other", new TextureFactory());
    other.setLocation(GameSettings.HEARING_DISTANCE / 2, 0);
    InteractiveSystem.play(Sound.HURT, other);
    assertEquals(0.5, InteractiveSystem.getSoundEvents(player).get(0).volume(), 1e-9);
    InteractiveSystem.play(Sound.HURT, player);
    assertEquals(1, InteractiveSystem.getSoundEvents(player).size(), "at once, heard as one");
    assertEquals(1, InteractiveSystem.getSoundEvents(player).get(0).volume());

    InteractiveSystem.unregister(player); // In a cave.
    assertTrue(InteractiveSystem.getSoundEvents(player).isEmpty());
    player.makeSound(Sound.SWORD);
    assertEquals(1, InteractiveSystem.getSoundEvents(player).size(), "their own");
    assertTrue(InteractiveSystem.getSoundEvents(other).stream()
        .noneMatch(event -> event.name().equals(Sound.SWORD.getFile())));
  }
}
