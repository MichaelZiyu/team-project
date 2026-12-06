package game.interactor.gamemodel.scene;

import game.interactor.World;
import game.interactor.gamemodel.Texture;
import game.interactor.gamemodel.daynight.DayClock;
import game.interactor.gamemodel.daynight.SkyTint;
import game.interactor.gamemodel.daynight.Sun;
import game.interactor.gamemodel.daynight.SunPosition;
import game.interactor.gamemodel.terrain.render.TerrainLight;
import game.interactor.gamemodel.weather.Ground;
import game.interactor.gamemodel.weather.ThunderSound;
import game.interactor.gamemodel.weather.Weather;
import game.interactor.gamemodel.weather.WeatherLayer;
import game.interactor.gamemodel.weather.WeatherSound;
import game.interactor.outputdata.RenderableData.Layer;
import game.interactor.outputdata.RenderableData.LoopingSound;
import game.interactor.outputdata.RenderableData.RenderableItem;
import game.interactor.outputdata.RenderableData.SoundEvent;
import game.settings.GameSettings;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Everything laid over the whole view: the time of day and the weather.
 *
 * <p>The filter keeps the game's clock (a day lasts {@link #DAY_SECONDS}), the sun that moves with
 * it, and the weather. Each {@link #tick} moves them on by one tick. For each frame it gives a
 * layer fixed to the screen ({@link #layer}): the sky's tint for the time of day (warm at dawn and
 * dusk, a dim blue at night), with the rain or snow over it; and what should be heard ({@link
 * #loopingSounds}, {@link #soundEvents}): rain, and thunder after lightning.
 *
 * <p>Other parts of the game can read how the sky lights the world: {@link #sun} for where the sun
 * is and how much daylight there is, and {@link #cloudCover} for how much the weather's clouds dim
 * it, for example to light the terrain.
 */
public class Filter extends Scene implements LightningSource {
  private static final long serialVersionUID = 1L;

  /** How long a whole day lasts, in seconds of play. */
  public static final double DAY_SECONDS = 600;

  /** The view size used until {@link #setViewSize} is called, in pixels. */
  static final int DEFAULT_VIEW_WIDTH = 800;

  /** The view size used until {@link #setViewSize} is called, in pixels. */
  static final int DEFAULT_VIEW_HEIGHT = 600;

  /**
   * How much any part of the sky's tint (red, green, blue or opacity) must change before a new
   * image is made for it; the tint changes slowly, so most frames reuse the same image.
   */
  static final int TINT_STEP = 2;

  /**
   * How many images the tint takes turns between, so that the one repainted for a new colour is
   * never one the renderer may still be drawing.
   */
  private static final int TINT_IMAGES = 3;

  private final DayClock clock;
  private final Sun sun;
  private final long seed;
  private final WeatherSound weatherSound = new WeatherSound();
  private final ThunderSound thunder;
  private transient WeatherLayer weather;

  /** Whether the terrain shows lightning strikes itself; see {@link #showStrikesOnTerrain}. */
  private boolean strikesOnTerrain;
  private Weather currentWeather = Weather.CLEAR;

  /** Weather asked for from another thread, not yet carried out; null if none is waiting. */
  private final AtomicReference<Weather> requestedWeather = new AtomicReference<>();
  /**
   * Time of day asked for from another thread, not yet carried out; null if none. Guarded by
   * {@code this}, so a request made while one is taken is never lost.
   */
  private transient Double requestedTime;
  /** The day's length, set from the debug menu's thread; null for the game's own. */
  private transient volatile Double customDaySeconds;
  private transient double dayTickCarry;
  /** The golden hour's strength, set from the debug menu's thread; null for the game's own. */
  private transient volatile Double customGoldenStrength;
  private transient Ground ground = Ground.FLAT;
  private int viewWidth = DEFAULT_VIEW_WIDTH;
  private int viewHeight = DEFAULT_VIEW_HEIGHT;
  private double cameraX;
  private double cameraY;
  private Color tintColour;
  private transient Texture tintTexture;
  private transient BufferedImage[] tintImages;
  private transient int nextTintImage;

  /** Creates the filter at the start of a day's morning, in clear weather. */
  public Filter() {
    this(new Random().nextLong());
  }

  /**
   * Creates the filter with repeatable weather; used by tests.
   *
   * @param seed seeds where rain falls and when lightning strikes
   */
  Filter(long seed) {
    this.seed = seed;
    this.clock = DayClock.forRealTime(DAY_SECONDS, 1.0 / GameSettings.FPS);
    this.sun = new Sun(clock);
    this.thunder = new ThunderSound(seed + 3);
    this.weather = newWeatherLayer();
  }

  /**
   * Carries out the weather and the time of day asked for from other threads, at once: the sky
   * shows them even while the world stands still.
   */
  @Override
  public void applyRequests() {
    Weather requested = requestedWeather.getAndSet(null);
    if (requested != null && requested != currentWeather) {
      setWeather(requested);
    }
    Double timeRequest;
    synchronized (this) {
      timeRequest = requestedTime;
      requestedTime = null;
    }
    if (timeRequest != null) {
      clock.setTimeOfDay(timeRequest);
      if (weather != null) { // A loaded filter has none until it is initialized.
        weather.setSunlight(sun.daylight());
      }
    }
  }

  /**
   * Whether a weather or a time of day asked for is still to be carried out. Until it is, the
   * weather and the clock still show what was before it.
   *
   * @return whether a request is waiting
   */
  public synchronized boolean hasRequests() {
    return requestedWeather.get() != null || requestedTime != null;
  }

  /**
   * Moves the time of day and the weather on by one tick ({@code 1 / GameSettings.FPS} seconds).
   *
   * @param world the world
   */
  @Override
  public void tick(World world) {
    double seconds = 1.0 / GameSettings.FPS;
    double dayLen = getDayLengthSeconds();
    if (dayLen > 0) {
      dayTickCarry += DAY_SECONDS / dayLen;
      int ticks = (int) dayTickCarry;
      dayTickCarry -= ticks;
      for (int i = 0; i < ticks; i++) {
        clock.tick();
      }
    }
    weather.setSunlight(sun.daylight());
    weather.update(seconds, cameraX, cameraY);
    weatherSound.update(seconds);
    thunder.update(seconds);
  }

  /**
   * Sets the filter up after construction or loading: its weather and the ground under it.
   *
   * @param ground the ground weather lands on
   */
  public void initialize(Ground ground) {
    this.weather = newWeatherLayer();
    this.weather.setWeather(currentWeather);
    this.weather.setSunlight(sun.daylight());
    setGround(ground);

    this.tintColour = null;
    this.tintTexture = null;
  }

  /**
   * Returns the layer to draw over the whole view for a frame: the sky's tint, then the weather
   * over it, both fixed to the screen. Remembers the camera, so the weather keeps falling around
   * it.
   *
   * @param cameraX the frame's camera x position, in world pixels
   * @param cameraY the frame's camera y position, in world pixels
   * @param characters the characters as the frame draws them, so rain splashes are not drawn on
   *     them
   * @return the layer; empty when there is nothing to lay over the view
   */
  public Layer layer(double cameraX, double cameraY, List<RenderableItem> characters) {
    this.cameraX = cameraX;
    this.cameraY = cameraY;
    List<RenderableItem> items = new ArrayList<>();
    Texture tint = tint();
    if (tint != null) {
      items.add(new RenderableItem(tint, 0, 0));
    }
    weather.setSplashBlockers(characters);
    BufferedImage painted = weather.paintFrame(cameraX, cameraY);
    if (painted != null) {
      items.add(
          new RenderableItem(new Texture(painted, painted.getWidth(), painted.getHeight()), 0, 0));
    }
    return Layer.onScreen(items);
  }

  /**
   * Returns the looping sounds to be heard now: rain.
   *
   * @return the sounds, at their volumes
   */
  public List<LoopingSound> loopingSounds() {
    return weatherSound.loops();
  }

  /**
   * Returns the sounds played once in the last moment: thunder.
   *
   * @return the sound events
   */
  public List<SoundEvent> soundEvents() {
    return thunder.events();
  }

  /**
   * Changes the weather. Rain, snow, the sky's darkening and the sound of rain change gradually.
   *
   * @param weather the new weather
   */
  public void setWeather(Weather weather) {
    this.currentWeather = weather;
    this.weather.setWeather(weather);
    weatherSound.setWeather(weather);
  }

  /**
   * Asks for the weather to change when requests are next carried out ({@link #applyRequests}).
   * Unlike {@link #setWeather}, this is safe to
   * call from any thread, such as one waiting on a weather service; if it is called again before
   * then, the later weather wins.
   *
   * @param weather the new weather
   */
  public void requestWeather(Weather weather) {
    requestedWeather.set(Objects.requireNonNull(weather, "weather"));
  }

  /**
   * Returns the weather.
   *
   * @return the weather last set
   */
  public Weather getWeather() {
    return currentWeather;
  }

  /**
   * Asks for the clock to be set when requests are next carried out ({@link #applyRequests}). Safe
   * to call from any thread; if it is called again before then, the later time wins.
   *
   * @param timeOfDay the time, from 0 (inclusive) to 1 (exclusive)
   */
  public synchronized void requestTimeOfDay(double timeOfDay) {
    this.requestedTime = timeOfDay;
  }

  /**
   * Sets how long a day lasts, from now on. Safe to call from any thread.
   *
   * @param seconds the day's length in seconds; 0 stops the clock
   */
  public void setDayLengthSeconds(double seconds) {
    this.customDaySeconds = seconds;
  }

  public double getDayLengthSeconds() {
    return customDaySeconds != null ? customDaySeconds : DAY_SECONDS;
  }

  /**
   * Sets how strongly dawn and dusk glow. Safe to call from any thread: the tint, painted on the
   * game's thread, follows the colour this gives at its next frame.
   *
   * @param strength 1 for the game's own glow
   */
  public void setGoldenHourStrength(double strength) {
    this.customGoldenStrength = strength;
  }

  /**
   * Returns how strongly dawn and dusk glow.
   *
   * @return the strength set, or 1 for the game's own glow
   */
  public double getGoldenHourStrength() {
    return customGoldenStrength != null ? customGoldenStrength : 1.0;
  }

  /**
   * Returns how the terrain is lit now: shadows falling away from the sun, longer when it is low;
   * sunlight and shadows fading through dusk to nothing at night; the edges facing a low sun gilded
   * at golden hour; and all of it dimmed by the weather's clouds.
   *
   * @return the terrain's light
   */
  public TerrainLight terrainLight() {
    SunPosition position = sun.position();
    double daylight = sun.daylight();
    return new TerrainLight(
            sun.shadowX(Ground.STEP_PX), sun.shadowY(Ground.STEP_PX), daylight, daylight, true, 0,
            0)
        .withGolden(Math.min(1, position.goldenHour() * getGoldenHourStrength()))
        .withSaturation(weather.saturation())
        .overcast(cloudCover());
  }

  /**
   * Returns the sun, which moves with the time of day.
   *
   * @return the sun
   */
  public Sun sun() {
    return sun;
  }

  /**
   * Returns the game's clock.
   *
   * @return the clock
   */
  public DayClock clock() {
    return clock;
  }

  /**
   * Returns how much of the sun the weather's clouds block right now, fading in and out with the
   * weather.
   *
   * @return from 0 (clear) to 1 (no sun gets through)
   */
  public double cloudCover() {
    return weather.cloudCover();
  }

  /**
   * Gives rain and snow the ground to land on.
   *
   * @param ground the ground, or {@code null} for flat ground
   */
  public void setGround(Ground ground) {
    this.ground = ground == null ? Ground.FLAT : ground;
    weather.setGround(this.ground);
  }

  /**
   * Sets the size of the view the layer covers. The weather starts afresh for the new size.
   *
   * @param widthPx the view's width, in pixels
   * @param heightPx the view's height, in pixels
   */
  public void setViewSize(int widthPx, int heightPx) {
    this.viewWidth = widthPx;
    this.viewHeight = heightPx;
    this.weather = newWeatherLayer();
    this.weather.setWeather(currentWeather);
    this.weather.setGround(ground);
    this.tintImages = null;
    this.tintColour = null;
    this.tintTexture = null;
  }

  /**
   * Returns where the lightning is up to, to share with other players.
   *
   * @return the lightning's state
   */
  public WeatherLayer.LightningState lightningState() {
    return weather.lightningState();
  }

  /**
   * Follows another player's lightning from now on, instead of this world's own.
   *
   * @param state where the other lightning is up to
   */
  public void followLightning(WeatherLayer.LightningState state) {
    weather.followLightning(state);
  }

  /**
   * Returns the weather, to change how it looks while testing (such as the rain's amount).
   *
   * @return the weather layer
   */
  public WeatherLayer weatherLayer() {
    return weather;
  }

  private WeatherLayer newWeatherLayer() {
    WeatherLayer layer = new WeatherLayer(viewWidth, viewHeight, seed);
    layer.setLightningListener(thunder::strike);
    layer.setTerrainLightning(strikesOnTerrain);
    return layer;
  }

  /**
   * Returns the sky's tint as a screen-sized image, or {@code null} in the middle of the day when
   * there is none. It is painted again only when the colour has changed enough to see, into the
   * image handed over longest ago.
   */
  private Texture tint() {
    Color colour = SkyTint.at(clock.timeOfDay(), getGoldenHourStrength());
    if (colour.getAlpha() == 0) {
      tintColour = null;
      tintTexture = null;
      return null;
    }
    if (tintTexture == null || farApart(colour, tintColour)) {
      BufferedImage image = nextTintImage();
      Graphics2D g = image.createGraphics();
      try {
        g.setComposite(AlphaComposite.Src);
        g.setColor(colour);
        g.fillRect(0, 0, viewWidth, viewHeight);
      } finally {
        g.dispose();
      }
      tintColour = colour;
      tintTexture = new Texture(image, viewWidth, viewHeight);
    }
    return tintTexture;
  }

  private BufferedImage nextTintImage() {
    if (tintImages == null) {
      tintImages = new BufferedImage[TINT_IMAGES];
    }
    nextTintImage = (nextTintImage + 1) % TINT_IMAGES;
    if (tintImages[nextTintImage] == null) {
      tintImages[nextTintImage] =
          new BufferedImage(viewWidth, viewHeight, BufferedImage.TYPE_INT_ARGB);
    }
    return tintImages[nextTintImage];
  }

  private static boolean farApart(Color a, Color b) {
    return Math.abs(a.getRed() - b.getRed()) >= TINT_STEP
        || Math.abs(a.getGreen() - b.getGreen()) >= TINT_STEP
        || Math.abs(a.getBlue() - b.getBlue()) >= TINT_STEP
        || Math.abs(a.getAlpha() - b.getAlpha()) >= TINT_STEP;
  }

  @Override
  public void showStrikesOnTerrain() {
    strikesOnTerrain = true;
    // A loaded filter has no weather layer until it is initialized, which applies this too.
    if (weather != null) {
      weather.setTerrainLightning(true);
    }
  }

  @Override
  public TerrainLight upcomingStrike() {
    return TerrainLight.lightningStrike(
        weather.upcomingStrikeAngle(), weather.upcomingStrikeIntensity());
  }

  @Override
  public double secondsUntilStrike() {
    return weather.secondsUntilStrike();
  }

  @Override
  public void setStrikeReady(boolean ready) {
    weather.setStrikeReady(ready);
  }

  @Override
  public boolean isStrikeBright() {
    return weather.isStrikeBright();
  }

  /**
   * Captures the current sky tint and weather as a screen-fixed layer.
   */
  @Override
  public List<Layer> getRenderableLayers(
          double cameraX,
          double cameraY,
          List<RenderableItem> characters
  ) {
    return List.of(layer(cameraX, cameraY, characters));
  }

  @Override
  public void loadTexture() {}
}
