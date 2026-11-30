package game.interactor.gameModel.scene;

import game.interactor.World;
import game.interactor.outputData.RenderableData;
import java.util.List;

/** Scene extension point for visual filters. Its update is currently empty. */
public class Filter extends Scene {

    @Override
    /** Reserved filter update hook. Currently performs no work. */
    public void tick(World world) {
    }

    /**
     * Returns the renderable layers of this scene.
     * Rendering is not implemented yet.
     */
    @Override
    public List<RenderableData.Layer> getRenderableLayers() {
        return List.of();
    }
}
