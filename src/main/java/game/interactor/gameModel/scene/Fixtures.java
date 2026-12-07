package game.interactor.gamemodel.scene;

import game.data.LoadTextureBoundary;
import game.interactor.World;
import game.interactor.gamemodel.Texture;
import game.interactor.gamemodel.fixtures.Fixture;
import game.interactor.gamemodel.fixtures.SavePoint;
import game.interactor.gamemodel.systems.InteractiveSystem;
import game.interactor.gamemodel.systems.systemboundaries.Collidable;
import game.interactor.gamemodel.systems.systemboundaries.FixtureUser;
import game.interactor.gamemodel.systems.systemboundaries.WorldSpot;
import game.interactor.gamemodel.terrain.BlockPos;
import game.interactor.gamemodel.terrain.SavePointSites;
import game.interactor.gamemodel.weather.Ground;
import game.interactor.outputdata.RenderableData;
import game.interactor.outputdata.RenderableData.LoopingSound;
import game.interactor.outputdata.RenderableData.RenderableItem;
import game.settings.GameSettings;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The fixtures in the world around the player, such as save points and goo: keeps them, moves
 * them on, and shows them, those that lie flat under the characters and those that stand among
 * them.
 *
 * <p>Save points stand where the map's {@link SavePointSites} put them, and are in the world
 * while the player is near them; each is lit while some player in the world lit it. Other
 * fixtures are put in the world by what happens, such as goo where a creeper burst, and stay
 * until they are gone. Each is in the {@link InteractiveSystem} while it
 * is in the world.
 */
public class Fixtures extends Scene implements StandingProps {
  private static final long serialVersionUID = 1L;

  private final transient Supplier<? extends Collidable> player;
  private final transient Supplier<? extends Collection<? extends FixtureUser>> users;
  private final transient SavePointSites savePointSites;
  private final transient Ground ground;
  private final transient LoadTextureBoundary textures;

  /** The save points in the world, by the tile under the bottom left corner of each. */
  private final transient Map<BlockPos, SavePoint> savePoints = new HashMap<>();

  /** The other fixtures in the world, in the order they were put there. */
  private final transient List<Fixture> placed = new ArrayList<>();

  /**
   * Creates the fixtures of a world.
   *
   * @param player returns whom the fixtures are kept around and heard by, asked each tick
   * @param users returns every player in the world, whose save points are lit, asked each tick
   * @param savePointSites where the save points stand
   * @param ground the ground the fixtures stand on
   * @param textures loads the fixtures' pictures
   */
  public Fixtures(Supplier<? extends Collidable> player,
          Supplier<? extends Collection<? extends FixtureUser>> users,
          SavePointSites savePointSites, Ground ground, LoadTextureBoundary textures) {
    this.player = player;
    this.users = users;
    this.savePointSites = savePointSites;
    this.ground = ground;
    this.textures = textures;
  }

  /**
   * Brings in the save points near the player and lets go of those far from them, lights those
   * someone lit and puts out the others, puts in the world what every computer was told
   * to, and moves every fixture on, letting go of those gone.
   */
  @Override
  public void tick(World world) {
    keepSavePointsAround(player.get());
    Collection<? extends FixtureUser> everyone = users.get();
    for (SavePoint savePoint : savePoints.values()) {
      savePoint.setLit(everyone.stream().anyMatch(savePoint::isLitBy));
    }
    for (Fixture fixture : InteractiveSystem.takePlacedFixtures()) {
      bringIn(fixture);
      placed.add(fixture);
    }
    for (Fixture fixture : all()) {
      fixture.tick();
    }
    for (Fixture gone : placed.stream().filter(Fixture::isGone).toList()) {
      placed.remove(gone);
      InteractiveSystem.unregister(gone);
    }
  }

  private void keepSavePointsAround(Collidable keeper) {
    if (keeper == null) {
      return;
    }
    double[] feet = keeper.getLocation();
    int reach = GameSettings.FIXTURE_KEEP_DISTANCE;
    List<BlockPos> near = savePointSites.within(
        Ground.tileAt(feet[0] - reach), Ground.tileAt(feet[1] - reach),
        Ground.tileAt(feet[0] + reach), Ground.tileAt(feet[1] + reach));
    savePoints.entrySet().removeIf(savePoint -> {
      boolean far = !near.contains(savePoint.getKey());
      if (far) {
        InteractiveSystem.unregister(savePoint.getValue());
      }
      return far;
    });
    for (BlockPos corner : near) {
      if (!savePoints.containsKey(corner)) {
        WorldSpot foot = SavePoint.footOf(corner);
        SavePoint savePoint = new SavePoint(foot.x(), foot.y());
        bringIn(savePoint);
        savePoints.put(corner, savePoint);
      }
    }
  }

  /** Stands a fixture on the ground, with its pictures, among those in the world. */
  private void bringIn(Fixture fixture) {
    fixture.standOn(ground);
    fixture.loadTexture(textures);
    InteractiveSystem.register(fixture);
  }

  /** Returns every fixture in the world. */
  private List<Fixture> all() {
    List<Fixture> all = new ArrayList<>(savePoints.values());
    all.addAll(placed);
    return all;
  }

  /** Returns the fixtures that lie flat on the ground, to draw under the characters. */
  @Override
  public List<RenderableData.Layer> getRenderableLayers(
      double cameraX, double cameraY, List<RenderableItem> characters) {
    List<RenderableItem> flat = new ArrayList<>();
    for (Fixture fixture : all()) {
      if (fixture.liesFlat() && fixture.getTexture() != null) {
        flat.add(picture(fixture));
      }
    }
    return List.of(RenderableData.Layer.inWorld(flat));
  }

  /** Returns the fixtures that stand up, to stand among the characters. */
  @Override
  public List<Prop> propsAround(
      double cameraX, double cameraY, List<RenderableItem> characters) {
    List<Prop> props = new ArrayList<>();
    for (Fixture fixture : all()) {
      if (!fixture.liesFlat() && fixture.getTexture() != null) {
        RenderableItem item = picture(fixture);
        props.add(new Prop(item, item.y()));
      }
    }
    return props;
  }

  /** Places a fixture's picture now, its foot at the bottom middle, as high as it stands. */
  private static RenderableItem picture(Fixture fixture) {
    double[] foot = fixture.getLocation();
    Texture texture = fixture.getTexture();
    return new RenderableItem(texture.still(), (int) Math.round(foot[0]),
        (int) Math.round(foot[1] + fixture.getElevation()));
  }

  /**
   * Returns the sounds the fixtures make on and on that the player hears: each sound once, as
   * loud as from the nearest fixture making it.
   */
  public List<LoopingSound> loopingSounds() {
    Collidable listener = player.get();
    if (listener == null || !listener.isCollidable()) {
      return List.of(); // In a cave, nothing of the world is heard.
    }
    double[] ears = listener.getLocation();
    Map<String, Double> loudest = new LinkedHashMap<>();
    for (Fixture fixture : all()) {
      String sound = fixture.getSoundLoop();
      if (sound == null) {
        continue;
      }
      double[] foot = fixture.getLocation();
      double distance = Math.hypot(foot[0] - ears[0], foot[1] - ears[1]);
      double volume = GameSettings.FIXTURE_SOUND_VOLUME
          * Math.max(0, 1 - distance / GameSettings.FIXTURE_HEARING_DISTANCE);
      if (volume > 0) {
        loudest.merge(sound, volume, Math::max);
      }
    }
    List<LoopingSound> sounds = new ArrayList<>();
    loudest.forEach((sound, volume) -> sounds.add(new LoopingSound(sound, volume)));
    return sounds;
  }

  @Override
  public void loadTexture() {
    for (Fixture fixture : all()) {
      fixture.loadTexture(textures);
    }
  }
}
