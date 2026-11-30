package game.interactor.gameModel.scene;

import game.interactor.World;
import game.interactor.outputData.RenderableData;
import java.util.List;

/**
 * responsible for holding and managing anything appeared on the map, including chuncked terrain
 * and interactable items
 */
public class GameMap extends Scene {

    @Override
    /** Reserved map update hook. Terrain and item updates are not implemented yet. */
    public void tick(World world) {
    }

    /**
     * Returns the renderable layers of this scene.
     * Rendering is not implemented yet.
     */
    @Override
    public List<RenderableData.Layer> getRenderableLayers(
            double cameraX,
            double cameraY,
            List<RenderableData.RenderableItem> characters
    ) {
        return List.of();
    }
}
