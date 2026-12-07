package game.interactor.gamemodel.fixtures;

/** The kinds of fixtures, for a computer to put in the world the ones it is told about. */
public enum FixtureType {
  GOO(Goo::new);

  /** Makes a fixture of a kind at a place. */
  @FunctionalInterface
  private interface Maker {
    Fixture make(double x, double y);
  }

  private final Maker maker;

  FixtureType(Maker maker) {
    this.maker = maker;
  }

  /**
   * Creates a fixture of this kind where it is put: which point of it that is, each kind says.
   *
   * @param x where it is put, x in world pixels
   * @param y where it is put, y in world pixels
   * @return the fixture
   */
  public Fixture create(double x, double y) {
    return maker.make(x, y);
  }
}
