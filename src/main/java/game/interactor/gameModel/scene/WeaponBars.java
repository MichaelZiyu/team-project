package game.interactor.gamemodel.scene;

import game.interactor.World;
import game.interactor.gamemodel.entities.Entity;
import game.interactor.gamemodel.entities.Player;
import game.interactor.outputdata.RenderableData;
import game.interactor.outputdata.RenderableData.RenderableItem;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Supplier;

/**
 * Shows two bars beside every player, about the weapon in their hand. At the right, while it
 * cools down, a cooldown bar: empty as the cooldown starts, filling up as it wears off, and gone
 * once the weapon is ready. At the left, while it is charged, a yellow charge bar: filling up as
 * it charges, and staying full once charged, until let go of.
 */
public class WeaponBars extends Scene {
  private static final long serialVersionUID = 1L;

  private final transient Supplier<? extends Collection<Entity>> entities;

  private transient SideBar cooldown;
  private transient SideBar charge;

  /**
   * Creates the bars.
   *
   * @param entities returns the entities in view, asked each frame
   */
  public WeaponBars(Supplier<? extends Collection<Entity>> entities) {
    this.entities = entities;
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
    if (cooldown == null) {
      cooldown = new SideBar(new Color(215, 215, 215), 1, 0);
      charge = new SideBar(new Color(245, 200, 40), -1, 0);
    }
    List<RenderableItem> bars = new ArrayList<>();
    for (Entity entity : entities.get()) {
      if (!(entity instanceof Player player) || player.isConcealed()) {
        continue;
      }
      double cooldownLeft = player.getCooldownLeft();
      if (cooldownLeft > 0) {
        bars.add(cooldown.beside(player, 1 - Math.min(1, cooldownLeft)));
      }
      double progress = player.getChargeProgress();
      if (progress > 0) {
        bars.add(charge.beside(player, Math.min(1, progress)));
      }
    }
    return List.of(RenderableData.Layer.inWorld(bars));
  }
}
