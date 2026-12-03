package menu.use_case.create_world;

/**
 * What the player typed on the New World screen.
 *
 * @param name the world's name as typed; may be blank
 * @param seed the seed as typed; may be blank
 */
public record CreateWorldInputData(String name, String seed) {}
