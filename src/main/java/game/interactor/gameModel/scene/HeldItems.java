package game.interactor.gameModel.scene;

import game.interactor.World;
import game.interactor.gameModel.Texture;
import game.interactor.gameModel.entities.Entity;
import game.interactor.gameModel.entities.Player;
import game.interactor.outputData.RenderableData;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Supplier;

/**
 * Shows the item each player holds, floating beside them. While they charge it, it floats the way
 * they aim instead.
 */
public class HeldItems extends Scene {
    private static final long serialVersionUID = 1L;

    /** How far from the middle of the player an item floats, in pixels. */
    private static final int DISTANCE = 44;

    /** Where an item floats when it is not aimed: to the right, a little up. */
    private static final double[] BESIDE = {0.9, 0.2};

    /** How far up and down an item bobs, in pixels, and how many ticks that takes. */
    private static final double BOB_HEIGHT = 3;
    private static final double BOB_TICKS = 90;

    private final transient Supplier<? extends Collection<Entity>> entities;
    private transient int ticks;

    /**
     * Creates the scene.
     *
     * @param entities returns the entities in view, asked each frame
     */
    public HeldItems(Supplier<? extends Collection<Entity>> entities) {
        this.entities = entities;
    }

    @Override
    public void tick(World world) {
        ticks++;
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
            if (entity instanceof Player player) {
                items.add(itemBeside(player));
            }
        }
        return List.of(RenderableData.Layer.inWorld(items));
    }

    private RenderableData.RenderableItem itemBeside(Player player) {
        Texture texture = player.getHeldItem().getTexture().still();
        double[] aim = player.getStateMachine().getAim();
        double[] direction = aim == null ? BESIDE : aim;
        double bob = BOB_HEIGHT * Math.sin(2 * Math.PI * ticks / BOB_TICKS);
        double x = player.getBox().getCenterX() + direction[0] * DISTANCE;
        double y = player.getBox().getCenterY() + player.getElevation()
                + direction[1] * DISTANCE + bob - texture.getHeight() / 2.0;
        return new RenderableData.RenderableItem(
                texture, (int) Math.round(x), (int) Math.round(y));
    }
}
