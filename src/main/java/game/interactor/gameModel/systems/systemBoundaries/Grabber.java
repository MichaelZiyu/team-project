package game.interactor.gamemodel.systems.systemboundaries;

/** An entity that grabs others, and is told whether its grab holds. */
public interface Grabber {

  /**
   * Its grab caught someone, who is held from now on.
   *
   * @param target whom it holds
   */
  void hold(InteractiveEntity target);

  /**
   * Someone it held broke free.
   *
   * @param target who broke free
   */
  void loseHold(InteractiveEntity target);
}
