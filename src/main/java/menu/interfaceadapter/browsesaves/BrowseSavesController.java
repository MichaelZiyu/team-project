package menu.interfaceadapter.browsesaves;

import menu.usecase.browsesaves.BrowseSavesInputBoundary;

/**
 * Interface-adapter controller for the Start Game action.
 * The action callback invokes this controller, which delegates to the
 * injected {@code BrowseSavesInputBoundary}.
 */

public final class BrowseSavesController {
  private final BrowseSavesInputBoundary inputBoundary;

  /**
   * Creates the controller.
   *
   * @param inputBoundary the use case it starts
   */
  public BrowseSavesController(BrowseSavesInputBoundary inputBoundary) {
    this.inputBoundary = inputBoundary;
  }

  /** Lists the saves. */
  public void browseSaves() {
    inputBoundary.execute();
  }
}
