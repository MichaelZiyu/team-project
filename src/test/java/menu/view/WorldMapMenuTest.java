package menu.view;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.interactor.outputdata.MapFrame;
import game.interactor.outputdata.MapObject;
import game.interactor.outputdata.MapObject.PlayerObject;
import game.interactor.outputdata.MapObject.SavePointObject;
import game.interactor.outputdata.TravelOffer;
import game.interactor.outputdata.WorldAtlas;
import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The map menu: dragged about, clicked to choose, W A S D for the next; Transport travels. */
class WorldMapMenuTest {

  private static final SavePointObject HERE = savePoint(0, 0, true);
  private static final SavePointObject EAST = savePoint(300, 0, false);
  private static final SavePointObject NORTH = savePoint(0, 300, true);
  private static final PlayerObject YOU = new PlayerObject("You", 40, 40, true);

  private static SavePointObject savePoint(double x, double y, boolean lit) {
    return new SavePointObject(x, y, x, y - 88, lit, List.of());
  }

  /** A map a pixel for each world pixel, its middle within 1000 of the player, at 40, 40. */
  private static final class Fake implements WorldAtlas {
    final List<MapObject> objects = List.of(HERE, EAST, NORTH, YOU);
    int closed;

    @Override
    public double[] home() {
      return new double[] {40, 40};
    }

    @Override
    public void paint(Graphics2D graphics, MapFrame frame, int tick) {
    }

    @Override
    public double[] toMap(MapFrame frame, double worldX, double worldY) {
      return new double[] {
        frame.width() / 2.0 + worldX - frame.centreX(),
        frame.height() / 2.0 - (worldY - frame.centreY())};
    }

    @Override
    public double scale() {
      return 1;
    }

    @Override
    public MapFrame keepInRange(MapFrame frame) {
      return frame.centredOn(Math.max(-1000, Math.min(1000, frame.centreX())),
          Math.max(-1000, Math.min(1000, frame.centreY())));
    }

    @Override
    public MapObject objectAt(MapFrame frame, double mapX, double mapY) {
      for (MapObject object : objects) {
        double[] at = toMap(frame, object.x(), object.y());
        if (Math.hypot(at[0] - mapX, at[1] - mapY) <= 10) {
          return object;
        }
      }
      return null;
    }

    @Override
    public MapObject next(MapObject from, int right, int up) {
      for (MapObject object : objects) {
        if (object.getClass() == from.getClass()
            && (object.x() - from.x()) * right + (object.y() - from.y()) * up > 0) {
          return object;
        }
      }
      return null;
    }

    @Override
    public void close() {
      closed++;
    }
  }

  private static WorldMapMenu menu(List<SavePointObject> travelled) {
    WorldMapMenu menu = new WorldMapMenu(60, travelled::add, () -> { });
    menu.setSize(800, 500);
    layOut(menu);
    return menu;
  }

  private static void layOut(Component component) {
    component.doLayout();
    if (component instanceof Container container) {
      for (Component child : container.getComponents()) {
        layOut(child);
      }
    }
  }

  @Test
  void openedWithMItIsOnlyToLookAtAroundThePlayerNothingChosen() {
    WorldMapMenu menu = menu(new ArrayList<>());
    menu.showMap(new Fake());
    assertFalse(menu.offersTravel());
    assertNull(menu.chosen());
    assertArrayEquals(new double[] {40, 40}, menu.centre());
    assertFalse(menu.canTransport());
    menu.choose(1, 0);
    assertNull(menu.chosen(), "W, A, S and D need something chosen");
  }

  @Test
  void aClickChoosesWhatIsThereAndAClickOnNothingChoosesNothing() {
    WorldMapMenu menu = menu(new ArrayList<>());
    menu.showMap(new Fake());
    MapFrame frame = new MapFrame(40, 40, mapWidth(menu), mapHeight(menu));
    double[] east = new Fake().toMap(frame, EAST.x(), EAST.y());
    menu.clickAt((int) Math.round(east[0]), (int) Math.round(east[1]));
    assertSame(EAST, menu.chosen());
    menu.clickAt(2, 2);
    assertNull(menu.chosen());
  }

  @Test
  void keysChooseTheNextOfTheSameKindThatWay() {
    WorldMapMenu menu = menu(new ArrayList<>());
    menu.showMap(new Fake());
    MapFrame frame = new MapFrame(40, 40, mapWidth(menu), mapHeight(menu));
    double[] you = new Fake().toMap(frame, YOU.x(), YOU.y());
    menu.clickAt((int) Math.round(you[0]), (int) Math.round(you[1]));
    assertSame(YOU, menu.chosen());
    menu.choose(1, 0);
    assertSame(YOU, menu.chosen(), "no other player: it stays");
  }

  @Test
  void draggingMovesTheMapWithinItsRange() {
    WorldMapMenu menu = menu(new ArrayList<>());
    menu.showMap(new Fake());
    menu.dragBy(100, 50);
    assertArrayEquals(new double[] {-60, 90}, menu.centre(), "the land follows the mouse");
    menu.dragBy(-10_000, 0);
    assertEquals(1000, menu.centre()[0]);
  }

  @Test
  void fromASavePointItIsChosenAndTransportGoesOnlyToLitOnes() {
    List<SavePointObject> travelled = new ArrayList<>();
    WorldMapMenu menu = menu(travelled);
    Fake atlas = new Fake();
    menu.offerTravel(new TravelOffer(atlas, HERE));
    assertTrue(menu.offersTravel());
    assertSame(HERE, menu.chosen());
    assertArrayEquals(new double[] {0, 0}, menu.centre());

    menu.choose(1, 0);
    assertSame(EAST, menu.chosen());
    assertFalse(menu.canTransport(), "east is not lit");
    menu.transport();
    assertTrue(travelled.isEmpty());

    menu.choose(0, 1);
    assertSame(NORTH, menu.chosen());
    assertTrue(menu.canTransport());
    menu.transport();
    assertEquals(List.of(NORTH), travelled);
  }

  @Test
  void closingItsMapClosesTheAtlasAndShowingAnotherClosesTheOld() {
    WorldMapMenu menu = menu(new ArrayList<>());
    Fake first = new Fake();
    menu.showMap(first);
    Fake second = new Fake();
    menu.offerTravel(new TravelOffer(second, HERE));
    assertEquals(1, first.closed);
    menu.closeMap();
    assertEquals(1, second.closed);
    assertNull(menu.chosen());
    menu.closeMap();
    assertEquals(1, second.closed, "once");
  }

  private static int mapWidth(WorldMapMenu menu) {
    return Math.max(1, mapOf(menu).getWidth());
  }

  private static int mapHeight(WorldMapMenu menu) {
    return Math.max(1, mapOf(menu).getHeight());
  }

  /** The map: the component the menu draws the land on. */
  private static Component mapOf(Container container) {
    for (Component child : container.getComponents()) {
      if (child.getClass().getSimpleName().equals("AtlasCanvas")) {
        return child;
      }
      if (child instanceof Container inner) {
        Component found = mapOf(inner);
        if (found != null) {
          return found;
        }
      }
    }
    return null;
  }
}
