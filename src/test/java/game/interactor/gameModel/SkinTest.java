package game.interactor.gameModel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import game.interactor.gameModel.core.Sound;
import org.junit.jupiter.api.Test;

/** Every skin has every animation and sound the default one has, and plays them for as long. */
class SkinTest {

  private static Path folder(String resource) throws URISyntaxException {
    return Path.of(SkinTest.class.getResource("/" + resource).toURI());
  }

  private static List<String> folders(Skin skin) throws IOException, URISyntaxException {
    try (Stream<Path> found = Files.list(folder(skin.getTexturePath()))) {
      return found.filter(Files::isDirectory).map(path -> path.getFileName().toString()).toList();
    }
  }

  /** How long an animation plays once, in ticks: its frames are named {@code NNN-ticks.png}. */
  private static int ticks(Skin skin, String animation) throws IOException, URISyntaxException {
    try (Stream<Path> frames = Files.list(folder(skin.getTexturePath() + "/" + animation))) {
      return frames.map(path -> path.getFileName().toString())
          .filter(name -> name.endsWith(".png"))
          .mapToInt(name -> Integer.parseInt(name.substring(name.indexOf('-') + 1, name.length() - 4)))
          .sum();
    }
  }

  @Test
  void aSkinIsFoundByItsId() {
    assertEquals(Skin.GPT, Skin.of("gpt"));
    assertEquals(Skin.CLAUDE, Skin.of("claude"));
    assertEquals("textures/player/claude", Skin.CLAUDE.getTexturePath());
  }

  @Test
  void anUnknownSkinIsTheDefault() {
    assertEquals(Skin.DEFAULT, Skin.of("dragon"));
    assertEquals(Skin.DEFAULT, Skin.of(null));
  }

  @Test
  void everySkinHasEveryAnimationOfTheDefault() throws Exception {
    List<String> needed = folders(Skin.DEFAULT);
    assertFalse(needed.isEmpty());
    for (Skin skin : Skin.values()) {
      List<String> has = folders(skin);
      for (String animation : needed) {
        assertTrue(has.contains(animation), skin + " has no " + animation);
        assertTrue(ticks(skin, animation) > 0, skin + "'s " + animation + " has no frames");
      }
    }
  }

  @Test
  void everySkinsActionsTakeAsLongAsTheDefaults() throws Exception {
    // How long an attack takes comes from its animation, so a skin must not change it.
    for (String animation : folders(Skin.DEFAULT)) {
      if (animation.startsWith("rest") || animation.startsWith("move") || animation.startsWith("run")) {
        continue;
      }
      int expected = ticks(Skin.DEFAULT, animation);
      for (Skin skin : Skin.values()) {
        assertEquals(expected, ticks(skin, animation), skin + "'s " + animation);
      }
    }
  }

  @Test
  void everySkinHasEverySoundItsPlayerMakes() {
    for (String file : Sound.getFiles()) {
      assertNotNull(SkinTest.class.getResource("/sounds/" + file + ".wav"), file);
    }
  }

  @Test
  void aSkinHasItsOwnSoundsButMonstersSoundTheSame() {
    assertEquals("actions/jump", Sound.JUMP.getFile(Skin.DEFAULT));
    assertEquals("actions/gpt/jump", Sound.JUMP.getFile(Skin.GPT));
    assertEquals("actions/claude/jump", Sound.JUMP.getFile(Skin.CLAUDE));
    assertEquals(Sound.ZOMBIE.getFile(), Sound.ZOMBIE.getFile(Skin.CLAUDE));
    assertTrue(Sound.STEP.getFile(Skin.GPT).startsWith("actions/gpt/step-"));
    assertNotEquals(Sound.getFiles().size(), Sound.values().length);
  }
}
