package game.interactor.gameModel;

import game.interactor.gameModel.core.Texture;

/** Something seen at a place for as long as its animation takes to play once. */
public final class Effect {

    private final Texture texture;
    private final double x;
    private final double y;
    private int remainingTicks;

    /**
     * Creates an effect.
     *
     * @param texture its animation, which no one else may be playing
     * @param x its middle, as drawn in the world, in pixels
     * @param y its middle, as drawn in the world, in pixels
     */
    public Effect(Texture texture, double x, double y) {
        this.texture = texture;
        this.x = x;
        this.y = y;
        this.remainingTicks = texture.getDurationTicks();
    }

    public void tick() {
        texture.tick();
        remainingTicks--;
    }

    public boolean isOver() {
        return remainingTicks <= 0;
    }

    public Texture getTexture() {
        return texture;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }
}
