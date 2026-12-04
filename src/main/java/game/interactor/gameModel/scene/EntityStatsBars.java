package game.interactor.gameModel.scene;

import game.interactor.World;
import game.interactor.gameModel.Texture;
import game.interactor.gameModel.entities.Entity;
import game.interactor.outputData.RenderableData;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** Shows entities' statistics above their heads: for now, their hp, under their name tag. */
public class EntityStatsBars extends Scene {
    private static final long serialVersionUID = 1L;

    private static final int BAR_WIDTH = 32;
    private static final int BAR_HEIGHT = 8;
    private static final int TEXT_WIDTH = 30;
    private static final int HEIGHT = 12;
    private static final int GAP = 2;
    private static final Font FONT = new Font(Font.SANS_SERIF, Font.BOLD, 10);

    private final transient Supplier<? extends Collection<Entity>> entities;

    /** What a bar shows; every bar showing the same shares one picture. */
    private record Hp(int hp, int maxHp) {}

    private final transient Map<Hp, Texture> pictures = new HashMap<>();

    /** Each name tag's picture by its text. */
    private final transient Map<String, Texture> nameTags = new HashMap<>();

    /**
     * Creates the bars.
     *
     * @param entities returns the entities in view, asked each frame
     */
    public EntityStatsBars(Supplier<? extends Collection<Entity>> entities) {
        this.entities = entities;
    }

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
        List<RenderableData.RenderableItem> bars = new ArrayList<>();
        for (Entity entity : entities.get()) {
            bars.add(above(entity, GAP, pictures.computeIfAbsent(
                    new Hp(entity.getStats().getHp(), entity.getStats().getMaxHp()),
                    EntityStatsBars::draw)));
            if (entity.getNameTag() != null) {
                bars.add(above(entity, GAP + HEIGHT, nameTags.computeIfAbsent(
                        entity.getNameTag(), EntityStatsBars::drawNameTag)));
            }
        }
        return List.of(RenderableData.Layer.inWorld(bars));
    }

    /** Puts a picture a number of pixels above an entity's head. */
    private static RenderableData.RenderableItem above(Entity entity, int gap, Texture picture) {
        double[] feet = entity.getLocation();
        return new RenderableData.RenderableItem(
                picture,
                (int) Math.round(feet[0]),
                (int) Math.round(feet[1] + entity.getElevation()) + entity.getHeight() + gap);
    }

    /** Draws the hp as a red bar on black, with the numbers to its right. */
    private static Texture draw(Hp stats) {
        BufferedImage image = new BufferedImage(
                BAR_WIDTH + GAP + TEXT_WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        int top = (HEIGHT - BAR_HEIGHT) / 2;
        graphics.setColor(Color.BLACK);
        graphics.fillRect(0, top, BAR_WIDTH, BAR_HEIGHT);
        graphics.setColor(Color.RED);
        graphics.fillRect(1, top + 1,
                (BAR_WIDTH - 2) * stats.hp() / stats.maxHp(), BAR_HEIGHT - 2);

        write(graphics, stats.hp() + "/" + stats.maxHp(), BAR_WIDTH + GAP);
        graphics.dispose();
        return new Texture(image, image.getWidth(), image.getHeight());
    }

    private static Texture drawNameTag(String name) {
        int width = (int) Math.ceil(FONT.getStringBounds(
                name, new FontRenderContext(null, true, false)).getWidth());
        BufferedImage image = new BufferedImage(width + 1, HEIGHT, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        write(graphics, name, 0);
        graphics.dispose();
        return new Texture(image, image.getWidth(), image.getHeight());
    }

    private static void write(Graphics2D graphics, String text, int x) {
        graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        graphics.setFont(FONT);
        // A shadow keeps it readable on snow.
        graphics.setColor(Color.BLACK);
        graphics.drawString(text, x + 1, HEIGHT - 1);
        graphics.setColor(Color.WHITE);
        graphics.drawString(text, x, HEIGHT - 2);
    }
}
