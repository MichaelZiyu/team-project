package game.interactor.gameModel.scene;

import game.data.LoadTextureBoundary;
import game.interactor.World;
import game.interactor.gameModel.Texture;
import game.interactor.gameModel.entities.Entity;
import game.interactor.inputData.WorldState;
import game.interactor.outputData.RenderableData;
import game.serverAccess.ServerSenderData;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Manages the simulation and rendering of registered entities.
 */
public class Entities extends Scene {
    private static final long serialVersionUID = 1L;


    private final Set<Entity> entities = new HashSet<>();

    /**
     * Advances all registered entities.
     */
    @Override
    public void tick(World world) {
        for (Entity entity : entities) {
            entity.tick();
        }
    }

    /**
     * Captures the current texture frame and position of each entity.
     *
     * Entities are sorted by descending world y coordinate
     * so that entities further back are drawn first.
     */
    @Override
    public List<RenderableData.Layer> getRenderableLayers(
            double cameraX,
            double cameraY,
            List<RenderableData.RenderableItem> characters
    ) {
        List<RenderableData.RenderableItem> items = new ArrayList<>();

        for (Entity entity : entities) {
            double[] location = entity.getLocation();
            Texture animation = entity.getTexture();

            // Capture the current frame without sharing
            // mutable animation playback state.
            Texture frame = new Texture(
                    animation.getImage(),
                    animation.getWidth(),
                    animation.getHeight()
            );

            items.add(new RenderableData.RenderableItem(
                    frame,
                    (int) Math.round(location[0]),
                    (int) Math.round(location[1])
            ));
        }

        // Draw entities further back before those in front.
        items.sort((a, b) -> Integer.compare(b.y(), a.y()));

        return List.of(RenderableData.Layer.inWorld(items));
    }

    /**
     * Registers an entity for simulation and rendering.
     */
    public void addEntity(Entity entity) {
        entities.add(entity);
    }

    @Override
    public void loadTexture() {
        for (Entity entity : entities) {
            entity.loadTexture();
        }
    }

    public void setTextureLoader(LoadTextureBoundary loader) {
        for (Entity entity : entities) {
            entity.setTextureLoader(loader);
        }
    }
}