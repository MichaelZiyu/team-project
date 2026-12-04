package game.interactor.gameModel.scene;

import game.data.LoadTextureBoundary;
import game.interactor.World;
import game.interactor.gameModel.Texture;
import game.interactor.gameModel.entities.Entity;
import game.interactor.gameModel.systems.inventorysystem.Inventory;
import game.interactor.gameModel.systems.inventorysystem.InventorySystem;
import game.interactor.gameModel.systems.inventorysystem.ItemStack;
import game.interactor.outputData.RenderableData;
import game.settings.GameSettings;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The hotbar: a row of {@link Inventory#HOTBAR_SIZE} slots at the bottom of the screen, showing
 * the items in them, with a frame around the selected one.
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

    /** How far into the bar the first slot's item is, across and down. */
    private static final int ITEM_INSET = (SLOT_PITCH + 2 - GameSettings.ITEM_SIZE) / 2;

    private static final Font COUNT_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 12);

    private final transient Supplier<? extends Entity> owner;
    private final transient LoadTextureBoundary textures;
    private final int viewWidth;
    private final int viewHeight;

    /** An item's picture with how many there are on it, kept until the picture moves on. */
    private record Counted(BufferedImage item, int count) {}

    private final transient Map<Counted, Texture> counted = new HashMap<>();

    private transient Texture bar;
    private transient Texture frame;

    /**
     * Creates the hotbar.
     *
     * @param owner returns whose items to show, asked each frame
     * @param textures loads the bar's pictures
     * @param viewWidth the width of the screen it is drawn on, in pixels
     * @param viewHeight the height of the screen it is drawn on, in pixels
     */
    public Hotbar(Supplier<? extends Entity> owner, LoadTextureBoundary textures,
                  int viewWidth, int viewHeight) {
        this.owner = owner;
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
        Inventory shown = owner.get().getInventory();

        List<RenderableData.RenderableItem> items = new ArrayList<>();
        items.add(new RenderableData.RenderableItem(bar, barX, barY));
        for (int slot = 0; slot < Inventory.HOTBAR_SIZE; slot++) {
            if (!shown.getStack(slot).isEmpty()) {
                items.add(new RenderableData.RenderableItem(
                        picture(shown.getStack(slot)),
                        barX + SLOT_PITCH * slot + ITEM_INSET,
                        barY + ITEM_INSET));
            }
        }
        items.add(new RenderableData.RenderableItem(frame,
                barX + SLOT_PITCH * shown.getSelectedSlot() - FRAME_OVERHANG,
                barY - FRAME_OVERHANG));
        return List.of(RenderableData.Layer.onScreen(items));
    }

    /** Returns an item's picture, with how many there are if there is more than one. */
    private Texture picture(ItemStack stack) {
        Texture item = InventorySystem.getItem(stack.item()).getTexture(owner.get());
        if (stack.count() == 1) {
            return item.still();
        }
        return counted.computeIfAbsent(
                new Counted(item.getImage(), stack.count()), key -> draw(item, stack.count()));
    }

    private static Texture draw(Texture item, int amount) {
        BufferedImage image = new BufferedImage(
                item.getWidth(), item.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        graphics.drawImage(item.getImage(), 0, 0, item.getWidth(), item.getHeight(), null);
        graphics.setFont(COUNT_FONT);
        String count = String.valueOf(amount);
        int x = item.getWidth() - graphics.getFontMetrics().stringWidth(count) - 1;
        // A shadow keeps the number readable on the item.
        graphics.setColor(Color.BLACK);
        graphics.drawString(count, x + 1, item.getHeight() - 1);
        graphics.setColor(Color.WHITE);
        graphics.drawString(count, x, item.getHeight() - 2);
        graphics.dispose();
        return new Texture(image, item.getWidth(), item.getHeight());
    }
}
