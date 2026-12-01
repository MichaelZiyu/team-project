package game.interactor.gameModel.scene;

import game.interactor.World;
import game.interactor.outputData.RenderableData;

import java.io.Serializable;
import java.util.List;

/**
 * A world subsystem responsible for simulation
 * and producing renderable layers.
 */
public abstract class Scene implements Serializable {
    private static final long serialVersionUID = 1L;
    /**
     * Advances this subsystem by one simulation tick.
     */
    public abstract void tick(World world);

    /**
     * Returns this scene's renderable layers in back-to-front order.
     *
     * @param cameraX the camera's world x coordinate
     * @param cameraY the camera's world y coordinate
     * @param characters character renderables already captured
     *                   for the current frame
     * @return the renderable layers of this scene
     */
    public abstract List<RenderableData.Layer> getRenderableLayers(
            double cameraX,
            double cameraY,
            List<RenderableData.RenderableItem> characters
    );

    public abstract void loadTexture();
}