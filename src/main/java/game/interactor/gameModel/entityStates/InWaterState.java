package game.interactor.gameModel.entityStates;

import game.interactor.gameModel.core.GameSettings;

/**
 * Wading in water: the entity moves slower. It lasts a single tick, and is given again every tick
 * the entity is found in water, so it ends as soon as the entity is out.
 */
public final class InWaterState extends SystemStatus {
    private static final long serialVersionUID = 1L;

    public InWaterState() {
        super(1);
    }

    @Override
    public double getSpeedBonus() {
        return -GameSettings.IN_WATER_SLOWDOWN;
    }
}
