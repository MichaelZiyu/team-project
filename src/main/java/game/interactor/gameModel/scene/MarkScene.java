package game.interactor.gameModel.scene;

import game.data.LoadTextureBoundary;
import game.interactor.World;
import game.interactor.gameModel.core.Texture;
import game.interactor.gameModel.entities.Entity;
import game.interactor.gameModel.entities.Mark;
import game.interactor.gameModel.entities.robots.Mob;
import game.interactor.outputData.RenderableData;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Shows the places mobs mark ({@link Mark}): a laser sniper's aim, a thin and faint red line that
 * thickens once it locks; her laser, a bright blue beam that fades; a shadow mage's shadow; and
 * her thrust, a band of shadow as long and as wide as it hits, which spreads, then fades.
 *
 * <p>A line is drawn as short pieces laid end to end, each a picture made once for its look and
 * its angle, to the degree, and kept: a line is long, and its whole picture would be large.
 */
public class MarkScene extends Scene {
    private static final long serialVersionUID = 1L;

    /** How long a piece of a long line is, in pixels. */
    private static final int PIECE = 32;

    /** How a line looks, a step at a time of its animation: its layers, the widest first. */
    private record Layer(float width, Color color) {}

    /** Each line's look, for each tick since it appeared: its last one is held. */
    private static final Map<Mark.Kind, List<List<Layer>>> LOOKS = Map.of(
            Mark.Kind.AIM, List.of(aim(1.5f, 90)),
            Mark.Kind.LOCK, List.of(
                    aim(2.5f, 120), aim(3.5f, 150), aim(5, 180), aim(6.5f, 200),
                    aim(5.5f, 180), aim(4.5f, 160), aim(4, 150)),
            Mark.Kind.BEAM, List.of(
                    beam(1.25f, 1), beam(1.1f, 1), beam(1, 1), beam(1, 0.9f), beam(0.95f, 0.8f),
                    beam(0.9f, 0.7f), beam(0.8f, 0.55f), beam(0.7f, 0.4f), beam(0.6f, 0.25f),
                    beam(0.5f, 0.12f)));

    /**
     * A thrust's look, a step at a time: its layers' widths are shares of the thrust's width, as
     * the mark says it: a thin violet edge, a shadowy inside that glows toward its middle, and a
     * light streak down it.
     */
    private static final List<List<Layer>> THRUST = List.of(
            thrust(0.55f, 1), thrust(0.8f, 1), thrust(1, 1), thrust(1, 0.9f), thrust(1, 0.75f),
            thrust(1, 0.55f), thrust(1, 0.35f), thrust(1, 0.15f));

    /** How many ticks each step of a line's look lasts. */
    private static final int TICKS_PER_LOOK = 2;

    private final transient Supplier<? extends Collection<Entity>> entities;
    private final transient LoadTextureBoundary loader;

    /** Each piece's picture, by its look, its length and its angle. */
    private final transient Map<String, Texture> pieces = new HashMap<>();

    /** What each mob marked last, and for how many ticks, to animate it. */
    private final transient Map<String, Mark.Kind> shown = new HashMap<>();
    private final transient Map<String, Integer> ages = new HashMap<>();

    private transient Texture shadow;

    /**
     * Creates the scene.
     *
     * @param entities returns the entities in view, asked each frame
     * @param loader loads the shadow's animation
     */
    public MarkScene(Supplier<? extends Collection<Entity>> entities, LoadTextureBoundary loader) {
        this.entities = entities;
        this.loader = loader;
    }

    private static List<Layer> aim(float width, int alpha) {
        return List.of(
                new Layer(width + 4, new Color(255, 40, 50, alpha / 4)),
                new Layer(width, new Color(255, 50, 60, alpha)));
    }

    private static List<Layer> beam(float widthScale, float alphaScale) {
        return List.of(
                new Layer(16 * widthScale, new Color(40, 140, 255, (int) (45 * alphaScale))),
                new Layer(9 * widthScale, new Color(70, 180, 255, (int) (130 * alphaScale))),
                new Layer(4 * widthScale, new Color(170, 235, 255, (int) (235 * alphaScale))),
                new Layer(1.5f * widthScale, new Color(255, 255, 255, (int) (255 * alphaScale))));
    }

    private static List<Layer> thrust(float widthScale, float alphaScale) {
        return List.of(
                new Layer(widthScale, new Color(185, 138, 240, (int) (150 * alphaScale))),
                new Layer(widthScale * 0.95f, new Color(26, 12, 44, (int) (70 * alphaScale))),
                new Layer(widthScale * 0.5f, new Color(107, 64, 168, (int) (45 * alphaScale))),
                new Layer(widthScale * 0.04f, new Color(221, 184, 255, (int) (210 * alphaScale))));
    }

    /** Returns a look whose widths are shares of a width, as that width. */
    private static List<Layer> sized(List<Layer> shares, double width) {
        return shares.stream()
                .map(layer -> new Layer((float) (layer.width() * width), layer.color()))
                .toList();
    }

    @Override
    public void tick(World world) {
        Map<String, Mark.Kind> now = new HashMap<>();
        for (Entity entity : entities.get()) {
            if (entity instanceof Mob mob && mob.getMark() != null) {
                now.put(mob.getId(), mob.getMark().kind());
            }
        }
        for (Map.Entry<String, Mark.Kind> mark : now.entrySet()) {
            boolean same = mark.getValue() == shown.get(mark.getKey());
            ages.put(mark.getKey(), same ? ages.get(mark.getKey()) + 1 : 0);
        }
        shown.clear();
        shown.putAll(now);
        ages.keySet().retainAll(now.keySet());
        if (shadow != null) {
            shadow.tick();
        }
    }

    @Override
    public void loadTexture() {
        shadow = loader.loadTexture("textures/mobs/shadowmage/shadow", 64, 72);
    }

    @Override
    public List<RenderableData.Layer> getRenderableLayers(
            double cameraX,
            double cameraY,
            List<RenderableData.RenderableItem> characters
    ) {
        List<RenderableData.RenderableItem> items = new ArrayList<>();
        for (Entity entity : entities.get()) {
            if (entity instanceof Mob mob && mob.getMark() != null) {
                draw(mob, mob.getMark(), items);
            }
        }
        return List.of(RenderableData.Layer.inWorld(items));
    }

    private void draw(Mob mob, Mark mark, List<RenderableData.RenderableItem> items) {
        if (mark.kind() == Mark.Kind.SHADOW) {
            if (shadow != null) {
                items.add(new RenderableData.RenderableItem(shadow.still(),
                        (int) Math.round(mark.x()), (int) Math.round(mark.y() + mark.height())));
            }
            return;
        }
        boolean sweep = mark.kind() == Mark.Kind.THRUST;
        List<List<Layer>> looks = sweep ? THRUST : LOOKS.get(mark.kind());
        int age = ages.getOrDefault(mob.getId(), 0) / TICKS_PER_LOOK;
        int look = Math.min(age, looks.size() - 1);
        List<Layer> layers = sweep ? sized(looks.get(look), mark.width()) : looks.get(look);
        String name = mark.kind() + "/" + look + (sweep ? "/" + Math.round(mark.width()) : "");
        Rectangle2D body = mob.getBox();
        double fromX = body.getCenterX();
        double fromY = body.getCenterY() + mob.getElevation();
        double toX = mark.x();
        double toY = mark.y() + mark.height();
        if (sweep) {
            // A thrust hits from the back of the mob's body: it is drawn from there.
            double length = Math.hypot(toX - fromX, toY - fromY);
            if (length > 0) {
                double alongX = (toX - fromX) / length;
                double alongY = (toY - fromY) / length;
                double back = Math.abs(alongX) * body.getWidth() / 2
                        + Math.abs(alongY) * body.getHeight() / 2;
                fromX -= alongX * back;
                fromY -= alongY * back;
            }
        }
        // A thrust is short, and wide and see-through: in one piece, it shows no seams.
        line(fromX, fromY, toX, toY, name, layers, sweep ? Integer.MAX_VALUE : PIECE, items);
    }

    /** Lays the pieces of a line end to end, each at most so long. */
    private void line(double fromX, double fromY, double toX, double toY, String lookName,
                      List<Layer> look, int longest, List<RenderableData.RenderableItem> items) {
        double length = Math.hypot(toX - fromX, toY - fromY);
        if (length < 1) {
            return;
        }
        double alongX = (toX - fromX) / length;
        double alongY = (toY - fromY) / length;
        int degrees = (int) Math.round(Math.toDegrees(Math.atan2(alongY, alongX)));
        for (double start = 0; start < length; start += longest) {
            int pieceLength = (int) Math.max(1, Math.round(Math.min(longest, length - start)));
            Texture piece = pieces.computeIfAbsent(lookName + "/" + pieceLength + "/" + degrees,
                    key -> drawPiece(look, pieceLength, degrees));
            double middle = start + pieceLength / 2.0;
            double x = fromX + alongX * middle;
            double y = fromY + alongY * middle;
            items.add(new RenderableData.RenderableItem(piece,
                    (int) Math.round(x), (int) Math.round(y - piece.getHeight() / 2.0)));
        }
    }

    /** Draws a piece of a line, its middle in the middle of its picture, turned to an angle. */
    private static Texture drawPiece(List<Layer> look, int length, int degrees) {
        float widest = look.getFirst().width();
        int side = (int) Math.ceil(length + widest + 2);
        BufferedImage image = new BufferedImage(side, side, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setRenderingHint(
                RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        // The world's up is the picture's down.
        graphics.rotate(-Math.toRadians(degrees), side / 2.0, side / 2.0);
        // A little over its length, so that pieces leave no gaps between them.
        double half = length / 2.0 + 0.5;
        for (Layer layer : look) {
            graphics.setColor(layer.color());
            graphics.setStroke(new BasicStroke(layer.width(), BasicStroke.CAP_BUTT,
                    BasicStroke.JOIN_MITER));
            graphics.draw(new Line2D.Double(
                    side / 2.0 - half, side / 2.0, side / 2.0 + half, side / 2.0));
        }
        graphics.dispose();
        return new Texture(image, side, side);
    }
}
