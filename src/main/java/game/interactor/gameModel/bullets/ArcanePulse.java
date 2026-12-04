package game.interactor.gameModel.bullets;

import game.interactor.gameModel.Texture;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.interactor.outputData.commands.HitCommand;
import game.settings.GameSettings;

/** The staff's bullet: rings of magic that go through everyone in their way. */
final class ArcanePulse extends Bullet {
    private static final long serialVersionUID = 1L;

    private final double directionX;
    private final double directionY;

    ArcanePulse(Texture texture, InteractiveEntity owner, double directionX, double directionY) {
        super(texture, owner,
                directionX * GameSettings.ARCANE_PULSE_SPEED,
                directionY * GameSettings.ARCANE_PULSE_SPEED);
        this.directionX = directionX;
        this.directionY = directionY;
    }

    @Override
    protected double getRange() {
        return GameSettings.ARCANE_PULSE_RANGE;
    }

    @Override
    public HitCommand hit(InteractiveEntity target) {
        return new HitCommand(
                target.getId(),
                getOwner().getId(),
                GameSettings.ARCANE_PULSE_DAMAGE,
                directionX * GameSettings.ARCANE_PULSE_KNOCKBACK,
                directionY * GameSettings.ARCANE_PULSE_KNOCKBACK,
                false);
    }
}
