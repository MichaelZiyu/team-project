package game.interactor.gamemodel.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.data.TextureFactory;
import game.interactor.gamemodel.entities.Player;
import game.interactor.gamemodel.systems.InteractiveSystem;
import game.interactor.outputdata.RenderableData.RenderableItem;
import game.settings.GameSettings;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The shield's bars: how much longer it can be held up, at the left; its rest, at the right. */
class ShieldBarsTest {

  private Player player;
  private ShieldBars bars;

  @BeforeEach
  void setUp() {
    InteractiveSystem.reset();
    InteractiveSystem.loadTexture(new TextureFactory());
    player = new Player("me", new TextureFactory());
    player.loadTexture();
    player.setLocation(1000, 500);
    bars = new ShieldBars(() -> player);
  }

  @AfterEach
  void tearDown() {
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

  @Test
  void raisedItsTimeLeftEmptiesAtTheLeftAndLoweredItsRestFillsUpAtTheRight() {
    assertTrue(drawn().isEmpty(), "nothing while it is neither up nor resting");
    player.raiseShield();
    run(GameSettings.SHIELD_TICKS / 2);
    assertEquals(1, drawn().size());
    RenderableItem left = drawn().get(0);
    assertTrue(left.x() < player.getLocation()[0] - player.getWidth() / 2.0 - SideBar.WIDTH,
        "at the left, beyond the weapon's bar");

    player.lowerShield();
    assertEquals(1, drawn().size());
    RenderableItem right = drawn().get(0);
    assertTrue(right.x() > player.getLocation()[0] + player.getWidth() / 2.0 + SideBar.WIDTH,
        "at the right, beyond the weapon's bar");
    run(GameSettings.SHIELD_COOLDOWN);
    assertTrue(drawn().isEmpty(), "ready again");
  }
}
