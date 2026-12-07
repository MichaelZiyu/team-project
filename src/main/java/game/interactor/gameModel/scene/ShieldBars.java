package game.interactor.gamemodel.scene;

import game.interactor.World;
import game.interactor.gamemodel.entities.Player;
import game.interactor.outputdata.RenderableData;
import game.interactor.outputdata.RenderableData.RenderableItem;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Shows the player on this computer two bars about their shield, beyond those about their
 * weapon. At the left, while it is raised, a blue bar of how much longer it can be held up: full
 * as it is raised, emptying until it gets too heavy. At the right, while it rests after being
 * lowered, a cooldown bar: empty as it is lowered, filling up until it can be raised again.
 */
public class ShieldBars extends Scene {
  private static final long serialVersionUID = 1L;

  /** The column the bars are in on each side: beyond the weapon's. */
  private static final int COLUMN = 1;

  private final transient Supplier<? extends Player> player;

  private transient SideBar timeLeft;
  private transient SideBar cooldown;

  /**
   * Creates the bars.
   *
   * @param player returns the player on this computer, asked each frame
   */
  public ShieldBars(Supplier<? extends Player> player) {
    this.player = player;
  }

  @Override
  public void tick(World world) {
  }

  @Override
  public void loadTexture() {
  }

  @Override
  public List<RenderableData.Layer> getRenderableLayers(
      double cameraX, double cameraY, List<RenderableItem> characters) {
    Player shown = player == null ? null : player.get();
    if (shown == null || shown.isConcealed()) {
      return List.of();
    }
    if (timeLeft == null) {
      timeLeft = new SideBar(new Color(95, 185, 255), -1, COLUMN);
      cooldown = new SideBar(new Color(150, 175, 200), 1, COLUMN);
    }
    List<RenderableItem> bars = new ArrayList<>();
    double left = shown.getShieldTimeLeft();
    if (left > 0) {
      bars.add(timeLeft.beside(shown, left));
    }
    double resting = shown.getShieldCooldownLeft();
    if (resting > 0) {
      bars.add(cooldown.beside(shown, 1 - resting));
    }
    return List.of(RenderableData.Layer.inWorld(bars));
  }
}
