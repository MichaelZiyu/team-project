package game.interactor.gameModel.scene;

import game.interactor.World;
import game.interactor.gameModel.core.Texture;
import game.interactor.gameModel.combat.bullets.Bullet;
import game.interactor.gameModel.Effect;
import game.interactor.gameModel.systems.InteractiveSystem;
import game.interactor.outputData.RenderableData;

import java.util.ArrayList;
import java.util.List;

/** Shows the bullets in the air, and the effects of attacks. */
public class Effects extends Scene {
    private static final long serialVersionUID = 1L;

    @Override
    public void tick(World world) {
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
        for (Effect effect : InteractiveSystem.getEffects()) {
            items.add(centred(effect.getTexture(), effect.getX(), effect.getY()));
        }
        for (Bullet bullet : InteractiveSystem.getBullets()) {
            if (!bullet.isSeen()) {
                continue; // Seen only by its trail.
            }
            double[] location = bullet.getLocation();
            items.add(centred(bullet.getTexture(), location[0], location[1]));
        }
        return List.of(RenderableData.Layer.inWorld(items));
    }

    /** Places a picture by its middle. */
    private static RenderableData.RenderableItem centred(Texture texture, double x, double y) {
        return new RenderableData.RenderableItem(
                texture.still(),
                (int) Math.round(x),
                (int) Math.round(y - texture.getHeight() / 2.0));
    }
}
