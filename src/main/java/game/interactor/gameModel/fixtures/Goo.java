package game.interactor.gamemodel.fixtures;

import game.data.LoadTextureBoundary;
import game.interactor.gamemodel.DamageType;
import game.interactor.gamemodel.Texture;
import game.interactor.gamemodel.entitystates.StickyState;
import game.interactor.gamemodel.systems.systemboundaries.Altitude;
import game.interactor.gamemodel.systems.systemboundaries.Collidable;
import game.interactor.gamemodel.systems.systemboundaries.InteractiveEntity;
import game.interactor.gamemodel.systems.systemboundaries.Team;
import game.interactor.gamemodel.weather.Ground;
import game.settings.GameSettings;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Orange goo, which a creeper bursts into, covering a square of ground {@link
 * GameSettings#GOO_SIZE} across until it dries up. It is the mobs': whoever of their enemies
 * wades through it is slowed, cannot jump out, and is hurt by magic each time they have spent
 * another {@link GameSettings#GOO_DAMAGE_TICKS} in it, in all: someone who leaves it and comes
 * back carries on counting from where they were, until the goo is gone.
 */
public final class Goo extends Fixture implements Surface {

  private static final String TEXTURES = "textures/fixtures/goo";

  private Texture texture;

  /** How many more ticks it lies there. */
  private int ticksLeft = GameSettings.GOO_TICKS;

  /** How many ticks each who stood in it has spent in it, in all. */
  private final Map<InteractiveEntity, Integer> ticksIn = new IdentityHashMap<>();

  /**
   * Creates a puddle of goo, spread evenly around where it splashed: its foot, the middle of its
   * bottom edge, is half its size below there.
   *
   * @param x where it splashed, x in world pixels
   * @param y where it splashed, y in world pixels
   */
  public Goo(double x, double y) {
    super(x, y - GameSettings.GOO_SIZE / 2.0);
  }

  /** It rests where it splashed, in its middle. */
  @Override
  protected double[] restsAt() {
    double[] foot = getLocation();
    return new double[] {foot[0], foot[1] + GameSettings.GOO_SIZE / 2.0};
  }

  @Override
  public void loadTexture(LoadTextureBoundary loader) {
    texture = loader.loadTexture(TEXTURES, GameSettings.GOO_SIZE, GameSettings.GOO_SIZE);
  }

  @Override
  public Texture getTexture() {
    return texture;
  }

  /** Bubbles, and dries up a little more. */
  @Override
  public void tick() {
    if (texture != null) {
      texture.tick();
    }
    ticksLeft--;
  }

  @Override
  public boolean isGone() {
    return ticksLeft <= 0;
  }

  @Override
  public boolean liesFlat() {
    return true;
  }

  /** Someone on the ground at its level stands in it while their feet are on its square. */
  @Override
  public boolean isStoodOnBy(Collidable body) {
    if (body.getAltitude() != Altitude.GROUND
        || Math.abs(body.getElevation() - getElevation()) >= Ground.STEP_PX / 2.0) {
      return false;
    }
    double[] middle = restsAt();
    double[] feet = body.getLocation();
    double half = GameSettings.GOO_SIZE / 2.0;
    return Math.abs(feet[0] - middle[0]) <= half && Math.abs(feet[1] - middle[1]) <= half;
  }

  /**
   * Slows an enemy of the mobs for as long as they stand in it, and hurts them by magic each
   * time they have spent another {@link GameSettings#GOO_DAMAGE_TICKS} in it.
   */
  @Override
  public void affect(InteractiveEntity body) {
    if (!Team.MOBS.canHurt(body.getTeam())) {
      return;
    }
    // For the next tick only: given again every tick they still stand in it.
    body.addStatus(new StickyState(1));
    int ticks = ticksIn.merge(body, 1, Integer::sum);
    if (ticks % GameSettings.GOO_DAMAGE_TICKS == 0 && !body.isInvincible()) {
      body.takeDamage(DamageType.MAGIC.against(
          GameSettings.GOO_DAMAGE, body.getDefense(), body.getMagicResist()));
    }
  }
}
