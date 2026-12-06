package menu.usecase.browsesaves;

/**
 * Output boundary owned by the Browse Saves use case.
 * The interactor passes {@code BrowseSavesOutputData} through this interface.
 * The presenter implements the interface, so the interactor can report
 * results through the use-case contract.
 */

public interface BrowseSavesOutputBoundary {
  /**
   * Shows the result of listing the saves.
   *
   * @param result the result
   */
  void present(BrowseSavesOutputData result);
}
