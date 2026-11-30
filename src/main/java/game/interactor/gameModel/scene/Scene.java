package game.interactor.gameModel.scene;

import game.interactor.World;
import game.interactor.outputData.RenderableData;

import java.util.List;

/**
 * A world subsystem responsible for updating its own state
 * and producing its own renderable layers.
 */
public abstract class Scene {

    /**
     * Advances this subsystem using the owning world as context.
     */
    public abstract void tick(World world);

    /**
     * Returns this scene's renderable layers in back-to-front order.
     *
     * The returned layers must not share mutable animation
     * playback state with the scene.
     *
     * @return renderable layers, or an empty list if there is
     *         nothing to render
     */
    public abstract List<RenderableData.Layer> getRenderableLayers();
}