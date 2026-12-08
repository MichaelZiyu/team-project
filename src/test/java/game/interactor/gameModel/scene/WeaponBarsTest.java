package game.interactor.gamemodel.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.data.TextureFactory;
import game.interactor.gamemodel.entities.Entity;
import game.interactor.gamemodel.entities.Player;
import game.interactor.gamemodel.items.weapons.WeaponKind;
import game.interactor.gamemodel.systems.InteractiveSystem;
import game.interactor.outputdata.RenderableData.RenderableItem;
import game.settings.GameSettings;
import java.awt.Color;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class WeaponBarsTest {

  private Player player;
  private WeaponBars bars;

  @BeforeEach
  void startWithStaffInHand() {
    InteractiveSystem.reset();
    InteractiveSystem.loadTexture(new TextureFactory());
    player = new Player("me", new TextureFactory());
    player.loadTexture();
    player.takeStartingItems();
    player.takeUp(WeaponKind.RANGED,
        player.getArsenal().getRack(WeaponKind.RANGED).getWeapons().indexOf("staff"));
    player.setLocation(1000, 500);
    bars = new WeaponBars(() -> List.<Entity>of(player));
  }

  @AfterEach
  void forgetEverything() {
    InteractiveSystem.reset();
  }

  private List<RenderableItem> drawn() {
    return bars.getRenderableLayers(0, 0, List.of()).get(0).items();
  }

  private void run(int ticks) {
    for (int i = 0; i < ticks; i++) {
      InteractiveSystem.execute(InteractiveSystem.getCommands());
      player.tick();
      InteractiveSystem.tick();
    }
  }

  /** Returns how many pixels up the middle of a bar are filled in the charge bar's yellow. */
  private static int yellowPixels(RenderableItem bar) {
    int count = 0;
    var image = bar.texture().getImage();
    for (int y = 0; y < image.getHeight(); y++) {
      Color colour = new Color(image.getRGB(image.getWidth() / 2, y), true);
      if (colour.getRed() > 200 && colour.getGreen() > 150 && colour.getBlue() < 100) {
        count++;
      }
    }
    return count;
  }

  @Test
  void noBarWhileTheWeaponIsNeitherChargedNorCoolingDown() {
    assertTrue(drawn().isEmpty());
  }

  @Test
  void chargeBarIsYellowAtTheLeftFillingUpThenStayingFull() {
    player.attack();
    run(GameSettings.STAFF_CHARGE_TICKS / 2);
    assertEquals(1, drawn().size());
    RenderableItem half = drawn().get(0);
    assertTrue(half.x() < player.getLocation()[0] - player.getWidth() / 2.0, "at the left");
    int halfway = yellowPixels(half);
    assertTrue(halfway > 10 && halfway < 30, "half full: " + halfway);

    run(GameSettings.STAFF_CHARGE_TICKS);
    int full = yellowPixels(drawn().get(0));
    run(100);
    assertEquals(1, drawn().size(), "still shown once charged");
    assertEquals(full, yellowPixels(drawn().get(0)), "and full");
    assertTrue(full > halfway);
  }

  @Test
  void chargeBarIsGoneOnceLetGoOf() {
    player.attack();
    run(GameSettings.STAFF_CHARGE_TICKS + 1);
    player.stopAttacking();
    run(2);
    assertTrue(drawn().stream().allMatch(bar -> yellowPixels(bar) == 0),
        "no charge bar: at most the cooldown's, while its shot is under way");
  }

  @Test
  void cooldownBarIsGreyAtTheRight() {
    player.takeUp(WeaponKind.MELEE,
        player.getArsenal().getRack(WeaponKind.MELEE).getWeapons().indexOf("sword"));
    player.attack();
    run(1);
    List<RenderableItem> items = drawn();
    assertEquals(1, items.size());
    assertTrue(items.get(0).x() > player.getLocation()[0] + player.getWidth() / 2.0,
        "at the right");
    assertEquals(0, yellowPixels(items.get(0)));
  }
}
