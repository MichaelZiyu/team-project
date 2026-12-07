package game.interactor.outputdata.commands;

import game.interactor.gamemodel.fixtures.FixtureType;

/**
 * A fixture is put in the world at a place, such as goo where a creeper burst.
 *
 * @param fixture what kind of fixture
 * @param x the middle of its foot, in world pixels
 * @param y the bottom of its foot, in world pixels
 */
public record PlaceCommand(FixtureType fixture, double x, double y) implements SystemCommand {

  @Override
  public String format() {
    return "place," + fixture + "," + x + "," + y;
  }

  @Override
  public PlaceCommand rename(String from, String to) {
    return this;
  }
}
