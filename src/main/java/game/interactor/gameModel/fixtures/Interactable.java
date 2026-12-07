package game.interactor.gamemodel.fixtures;

import game.interactor.gamemodel.systems.systemboundaries.FixtureUser;

/** A fixture someone uses by pressing the interact key near it, such as a save point. */
public interface Interactable {

  /** Returns how near someone's feet must be to its foot to use it, in pixels. */
  double getReach();

  /**
   * Is used by someone.
   *
   * @param user who uses it
   */
  void interactWith(FixtureUser user);
}
