package game.interactor.gamemodel.fixtures;

import game.interactor.gamemodel.systems.systemboundaries.Collidable;
import game.interactor.gamemodel.systems.systemboundaries.InteractiveEntity;

/** A fixture that does something to whoever stands on it, such as goo. */
public interface Surface {

  /** Returns whether a body stands on it now: on the ground, its feet on it. */
  boolean isStoodOnBy(Collidable body);

  /**
   * Does to someone standing on it what it does, such as slowing them. Called once a tick for
   * each of those who stand on it, on the computer that decides about them.
   *
   * @param body who stands on it
   */
  void affect(InteractiveEntity body);
}
