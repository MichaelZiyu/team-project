package game.interactor.gameModel.items.weapons;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.EightWays;
import game.interactor.gameModel.core.Texture;
import game.interactor.gameModel.systems.InteractiveSystem;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import java.awt.geom.Point2D;

/** A slash seen each of eight ways, as big as the fan it reaches, round its user's middle. */
final class SlashLooks {

    /** The slash each way, in the order of {@link EightWays#NAMES}. */
    private final Texture[] ways = new Texture[EightWays.NAMES.size()];

    /** The name its slashes are registered under, followed by the way, for every computer. */
    private String name;

    /**
     * Loads the slash, from folders named "slash" and then the way.
     *
     * @param folder the folder the slashes' folders are in
     * @param reach how far the fan reaches, in pixels
     * @param name what its slashes are named, unlike any other item's, as every computer is told
     *     to show them
     */
    void load(LoadTextureBoundary loader, String folder, int reach, String name) {
        this.name = name;
        for (int i = 0; i < ways.length; i++) {
            ways[i] = loader.loadTexture(
                    folder + "/slash" + EightWays.NAMES.get(i), 2 * reach, 2 * reach);
            InteractiveSystem.registerLook(look(i), ways[i]);
        }
    }

    private String look(int way) {
        return name + "-" + EightWays.NAMES.get(way);
    }

    /** Shows the slash the nearest of the eight ways to a way, round a user's middle. */
    void show(InteractiveEntity user, double[] way) {
        int nearest = EightWays.nearest(way[0], way[1]);
        if (ways[nearest] != null) {
            Point2D middle = user.getSeenMiddle();
            InteractiveSystem.showEverywhere(user, look(nearest), middle.getX(), middle.getY());
        }
    }
}
