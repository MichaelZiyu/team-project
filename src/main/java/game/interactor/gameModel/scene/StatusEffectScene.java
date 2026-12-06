package game.interactor.gameModel.scene;

import game.data.LoadTextureBoundary;
import game.interactor.World;
import game.interactor.gameModel.core.Texture;
import game.interactor.gameModel.entities.Entity;
import game.interactor.gameModel.entityStates.StatusState;
import game.interactor.outputData.RenderableData;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Shows the effect of every status an entity is under, such as the stars of being stunned.
 *
 * <p>The effects are laid over the entity and each other. Their images are transparent and cover
 * the whole entity and some room around it, so each has its effect where it belongs: over the
 * head, around the body or under the feet.
 */
public class StatusEffectScene extends Scene {
    private static final long serialVersionUID = 1L;

    /** How wide an effect's images are drawn, in pixels. */
    public static final int WIDTH = 96;
    /** How tall an effect's images are drawn, in pixels. */
    public static final int HEIGHT = 128;

    /** How much of an effect is under the entity's feet, in pixels. */
    private static final int UNDER_FEET = 16;

    private final transient Supplier<? extends Collection<Entity>> entities;
    private final transient LoadTextureBoundary loader;

    /** Each status's animation by its folder, loaded when first seen. */
    private final transient Map<String, Texture> textures = new HashMap<>();

    /**
     * Creates the scene.
     *
     * @param entities returns the entities in view, asked each frame
     * @param loader loads the animations
     */
    public StatusEffectScene(
            Supplier<? extends Collection<Entity>> entities, LoadTextureBoundary loader) {
        this.entities = entities;
        this.loader = loader;
    }

    @Override
    public void tick(World world) {
        textures.values().forEach(Texture::tick);
    }

    @Override
    public void loadTexture() {
    }

    @Override
    public List<RenderableData.Layer> getRenderableLayers(
            double cameraX,
            double cameraY,
            List<RenderableData.RenderableItem> characters
    ) {
        List<RenderableData.RenderableItem> items = new ArrayList<>();
        for (Entity entity : entities.get()) {
            if (entity.isConcealed()) {
                continue;
            }
            for (StatusState status : entity.getStateMachine().getStatuses()) {
                if (status.getTexturePath() != null) {
                    items.add(over(entity, status.getTexturePath()));
                }
            }
        }
        return List.of(RenderableData.Layer.inWorld(items));
    }

    private RenderableData.RenderableItem over(Entity entity, String texturePath) {
        Texture texture = textures.computeIfAbsent(
                texturePath, path -> loader.loadTexture(path, WIDTH, HEIGHT));
        double[] feet = entity.getLocation();
        return new RenderableData.RenderableItem(
                texture.still(),
                (int) Math.round(feet[0]),
                (int) Math.round(feet[1] + entity.getElevation()) - UNDER_FEET);
    }
}
