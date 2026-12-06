package game.interactor.gameModel.scene;

import game.data.LoadTextureBoundary;
import game.interactor.World;
import game.interactor.gameModel.core.Texture;
import game.interactor.gameModel.entities.Entity;
import game.interactor.gameModel.entities.Player;
import game.interactor.gameModel.items.weapons.WeaponKind;
import game.interactor.gameModel.systems.inventorysystem.InventorySystem;
import game.interactor.gameModel.systems.inventorysystem.Wielding;
import game.interactor.gameModel.systems.systemBoundaries.Collidable;
import game.interactor.outputData.RenderableData;
import game.interactor.gameModel.core.GameSettings;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Supplier;

/**
 * Shows the weapons each player carries at hand floating beside them: the ranged one on their
 * left and the melee one on their right, the one in hand higher up and bobbing, until they use
 * it. While they charge it, an arrow in front of them shows the way they aim, and a frame the
 * enemy they aim at. Only their own computer knows about that.
 */
public class HeldItemsScene extends Scene {
    private static final long serialVersionUID = 1L;

    /** Where an item of the usual size floats, from the middle of the player, in pixels. */
    private static final int ITEM_SIDE = 40;
    private static final int ITEM_UP = 9;

    /** How much higher the weapon in hand floats than the other, in pixels. */
    private static final int IN_HAND_UP = 8;

    /** How far up and down an item bobs, in pixels, and how many ticks that takes. */
    private static final double BOB_HEIGHT = 3;
    private static final double BOB_TICKS = 90;

    private static final int ARROW_SIZE = 48;

    /** How far in front of the middle of the player the arrow is, in pixels. */
    private static final int ARROW_DISTANCE = 72;

    private final transient Supplier<? extends Collection<Entity>> entities;
    private final transient LoadTextureBoundary loader;
    /** The size of the frame around an enemy, in pixels. */
    private static final int FRAME_WIDTH = 64;
    private static final int FRAME_HEIGHT = 80;

    private transient Texture arrow;
    private transient Texture frame;
    private transient int ticks;

    /**
     * Creates the scene.
     *
     * @param entities returns the entities in view, asked each frame
     * @param loader loads the arrow and the frame
     */
    public HeldItemsScene(
            Supplier<? extends Collection<Entity>> entities, LoadTextureBoundary loader) {
        this.entities = entities;
        this.loader = loader;
    }

    @Override
    public void tick(World world) {
        ticks++;
        frame.tick();
    }

    @Override
    public void loadTexture() {
        arrow = loader.loadTexture("textures/hud/aim", ARROW_SIZE, ARROW_SIZE);
        frame = loader.loadTexture("textures/hud/lock", FRAME_WIDTH, FRAME_HEIGHT);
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
                double[] aim = player.getStateMachine().getAim();
                boolean inUse = aim != null || player.getStateMachine().isBusy();
                for (WeaponKind kind : WeaponKind.values()) {
                    floatWeapon(items, player, kind, inUse);
                }
                if (aim != null) {
                    items.add(near(player, pointing(aim),
                            aim[0] * ARROW_DISTANCE, aim[1] * ARROW_DISTANCE));
                    Collidable target = player.getStateMachine().getTarget();
                    if (target != null) {
                        items.add(near(target, frame.still(), 0, 0));
                    }
                }
            }
        }
        return List.of(RenderableData.Layer.inWorld(items));
    }

    /**
     * Shows a player's weapon of a kind floating on its side of them, unless they carry none or
     * it is in their hand and in use.
     */
    private void floatWeapon(List<RenderableData.RenderableItem> items, Player player,
            WeaponKind kind, boolean inUse) {
        Wielding wielding = player.getWielding();
        String name = wielding.of(kind);
        boolean inHand = kind == wielding.inHand();
        if (name.equals(InventorySystem.EMPTY_HANDS) || inHand && inUse) {
            return;
        }
        Texture item = InventorySystem.getWeapon(name).getFloatingTexture(player).still();
        // A bigger one floats further out, so that it does not cover the player.
        double out = ITEM_SIDE + (item.getWidth() - GameSettings.ITEM_SIZE) / 2.0;
        double right = kind == WeaponKind.MELEE ? out : -out;
        double up = ITEM_UP;
        if (inHand) {
            up += IN_HAND_UP + BOB_HEIGHT * Math.sin(2 * Math.PI * ticks / BOB_TICKS);
        }
        items.add(near(player, item, right, up));
    }

    /** Places the middle of a picture to the right of and above the middle of a body. */
    private static RenderableData.RenderableItem near(
            Collidable body, Texture picture, double right, double up) {
        double x = body.getBox().getCenterX() + right;
        double y = body.getBox().getCenterY() + body.getElevation() + up;
        return new RenderableData.RenderableItem(
                picture,
                (int) Math.round(x),
                (int) Math.round(y - picture.getHeight() / 2.0));
    }

    /** Draws the arrow, which points right in its image, turned another way. */
    private Texture pointing(double[] direction) {
        BufferedImage image =
                new BufferedImage(ARROW_SIZE, ARROW_SIZE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        graphics.rotate(
                Math.atan2(-direction[1], direction[0]), ARROW_SIZE / 2.0, ARROW_SIZE / 2.0);
        graphics.drawImage(arrow.getImage(), 0, 0, ARROW_SIZE, ARROW_SIZE, null);
        graphics.dispose();
        return new Texture(image, ARROW_SIZE, ARROW_SIZE);
    }
}
