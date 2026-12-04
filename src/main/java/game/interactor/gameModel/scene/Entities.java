package game.interactor.gameModel.scene;

import game.data.LoadTextureBoundary;
import game.interactor.World;
import game.interactor.gameModel.Texture;
import game.interactor.gameModel.entities.Entity;
import game.interactor.gameModel.weather.Ground;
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

    /** Things standing among the characters, such as trees; none until set. */
    private transient StandingProps props;

    /** The ground everyone stands on; level until set. */
    private transient Ground ground;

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
        List<StandingProps.Standing> standings = new ArrayList<>();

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

            // Drawn as high as their feet are: on their terrace, or in the air.
            RenderableData.RenderableItem item = new RenderableData.RenderableItem(
                    frame,
                    (int) Math.round(location[0]),
                    (int) Math.round(location[1] + entity.getElevation())
            );
            items.add(item);
            standings.add(new StandingProps.Standing(item, entity.getElevation()));
        }

        // Draw everything further back (higher y) before what is in front,
        // characters and the things standing among them alike.
        List<StandingProps.Prop> standing = new ArrayList<>();
        for (RenderableData.RenderableItem item : items) {
            standing.add(new StandingProps.Prop(item, item.y()));
        }
        if (props != null) {
            standing.addAll(props.propsAround(cameraX, cameraY, items));
            // Raised ground in front of a character goes just over them: after them at the same
            // depth, which the sort, being stable, keeps.
            standing.addAll(props.coverings(standings));
        }
        standing.sort((a, b) -> Integer.compare(b.depthY(), a.depthY()));
        List<RenderableData.RenderableItem> sorted = new ArrayList<>();
        for (StandingProps.Prop prop : standing) {
            sorted.add(prop.item());
        }

        return List.of(RenderableData.Layer.inWorld(sorted));
    }

    /**
     * Sets the things that stand among the characters, such as trees,
     * to be drawn together with them, sorted by depth.
     *
     * @param props the things, or null for none
     */
    public void standAmong(StandingProps props) {
        this.props = props;
    }

    /**
     * Sets the ground everyone here stands on, and anyone added later.
     *
     * @param ground the ground, or null for level ground
     */
    public void standOn(Ground ground) {
        this.ground = ground;
        for (Entity entity : entities) {
            entity.setGround(ground);
        }
    }

    /** Returns everyone here now. Adding or removing entities does not change the list. */
    public List<Entity> getEntities() {
        return List.copyOf(entities);
    }

    /** Returns the entity with an ID, or null if there is none. */
    public Entity getEntity(String id) {
        for (Entity entity : entities) {
            if (entity.getId().equals(id)) {
                return entity;
            }
        }
        return null;
    }

    /**
     * Registers an entity for simulation and rendering.
     */
    public void addEntity(Entity entity) {
        entity.setGround(ground);
        entities.add(entity);
    }

    /**
     * Removes an entity that died or left, and ends its interactions.
     *
     * @param entity the entity to remove
     */
    public void removeEntity(Entity entity) {
        entities.remove(entity);
        entity.stopInteracting();
    }

    /** Lets entities loaded from a save interact again. */
    public void startInteracting() {
        for (Entity entity : entities) {
            entity.startInteracting();
        }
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