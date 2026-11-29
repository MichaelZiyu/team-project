package game.interactor.gameModel.scene;

import game.interactor.World;
import game.interactor.gameModel.entities.Entity;

import java.util.HashSet;
import java.util.Set;

/** Scene that ticks every registered entity in unspecified set iteration order. */
public class Entities extends Scene {

    private Set<Entity> entities = new HashSet<>();

    @Override
    /** Ticks all entities in this scene. The world argument is currently unused. */
    public void tick(World world) {
        for (Entity entity : entities) {
            entity.tick();
        }
    }
}
