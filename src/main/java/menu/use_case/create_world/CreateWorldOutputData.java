package menu.use_case.create_world;

/** What the Create World use case decided. */
public sealed interface CreateWorldOutputData {

  /**
   * The world can be made.
   *
   * @param name its name, which no save uses yet
   * @param seed the seed to build it from
   */
  record Ready(String name, long seed) implements CreateWorldOutputData {}

  /** The saves could not be read, so a free name could not be chosen. */
  record CatalogUnavailable() implements CreateWorldOutputData {}
}
