package game.interactor.gameModel.scene;

import game.data.LoadTextureBoundary;
import game.interactor.World;
import game.interactor.gameModel.Inventory;
import game.interactor.gameModel.Texture;
import game.interactor.outputData.RenderableData;
import java.util.List;
import java.util.function.Supplier;

/**
 * The hotbar: a row of {@link Inventory#HOTBAR_SIZE} slots at the bottom of the screen, with a
 * frame around the selected one. The slots are empty until items are added.
 */
public class Hotbar extends Scene {
    private static final long serialVersionUID = 1L;

    /** The bar's size on screen: its texture is 181×21 pixels, drawn twice as big. */
    static final int BAR_WIDTH = 362;
    static final int BAR_HEIGHT = 42;

    /** The selected frame's size on screen: 23×23 pixels, drawn twice as big. */
    static final int FRAME_SIZE = 46;

    /** How far apart the slots are on screen. */
    static final int SLOT_PITCH = 40;

    /** The gap between the bar and the bottom of the screen. */
    static final int BOTTOM_GAP = 4;

    /** How far the frame sticks out past its slot, on each side. */
    private static final int FRAME_OVERHANG = (FRAME_SIZE - (SLOT_PITCH + 2)) / 2;

    private final transient Supplier<Inventory> inventory;
    private final transient LoadTextureBoundary textures;
    private final int viewWidth;
    private final int viewHeight;
    private transient Texture bar;
    private transient Texture frame;

    /**
     * Creates the hotbar.
     *
     * @param inventory returns the inventory whose selected slot is shown, asked each frame
     * @param textures loads the bar's pictures
     * @param viewWidth the width of the screen it is drawn on, in pixels
     * @param viewHeight the height of the screen it is drawn on, in pixels
     */
    public Hotbar(Supplier<Inventory> inventory, LoadTextureBoundary textures,
                  int viewWidth, int viewHeight) {
        this.inventory = inventory;
        this.textures = textures;
        this.viewWidth = viewWidth;
        this.viewHeight = viewHeight;
    }

    @Override
    public void tick(World world) {
    }

    @Override
    public void loadTexture() {
        bar = textures.loadTexture("textures/hud/hotbar", BAR_WIDTH, BAR_HEIGHT);
        frame = textures.loadTexture("textures/hud/hotbar_selected", FRAME_SIZE, FRAME_SIZE);
    }

    @Override
    public List<RenderableData.Layer> getRenderableLayers(
            double cameraX,
            double cameraY,
            List<RenderableData.RenderableItem> characters
    ) {
        int barX = (viewWidth - BAR_WIDTH) / 2;
        int barY = viewHeight - BAR_HEIGHT - BOTTOM_GAP;
        int slot = inventory.get().getSelectedSlot();
        return List.of(RenderableData.Layer.onScreen(List.of(
                new RenderableData.RenderableItem(bar, barX, barY),
                new RenderableData.RenderableItem(frame,
                        barX + SLOT_PITCH * slot - FRAME_OVERHANG, barY - FRAME_OVERHANG))));
    }
}
