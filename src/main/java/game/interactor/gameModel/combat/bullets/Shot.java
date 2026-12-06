package game.interactor.gameModel.combat.bullets;

import game.interactor.gameModel.combat.DamageType;
import game.interactor.gameModel.core.Texture;
import game.interactor.gameModel.entityStates.StatusType;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.interactor.outputData.commands.HitCommand;
import java.util.List;

/**
 * A mob's shot: it hits only whom it touches, as hard as its kind does, and may put them under
 * a status. Aimed at a place, it vanishes there if it touches no one on the way.
 */
abstract class Shot extends Bullet {
    private static final long serialVersionUID = 1L;

    Shot(Texture texture, double x, double y,
            double directionX, double directionY, double range, double speed) {
        super(texture, x, y, directionX * speed, directionY * speed, range);
    }

    /** Returns how much hp it takes from whom it hits. */
    protected abstract int getDamage();

    /** Returns how far it knocks whom it hits along the way it flies, in pixels. */
    protected abstract double getKnockback();

    /** Returns what kind of harm it does: physical, unless it is magic. */
    protected DamageType getDamageType() {
        return DamageType.PHYSICAL;
    }

    /** Returns the status it puts whom it hits under, or null for none. */
    protected abstract StatusType getStatus();

    /** Returns how long that status lasts, in ticks. */
    protected abstract int getStatusTicks();

    /**
     * Returns which way it knocks someone it hits, for a length of 1: by default, the way it
     * flies.
     */
    protected double[] knockbackWay(InteractiveEntity owner, InteractiveEntity target) {
        return getHeading();
    }

    @Override
    public List<HitCommand> explode(
            InteractiveEntity owner, List<InteractiveEntity> targets) {
        return targets.stream()
                .filter(this::touches)
                .map(target -> {
                    double[] way = knockbackWay(owner, target);
                    return new HitCommand(
                            target.getId(),
                            owner.getId(),
                            getDamage(),
                            way[0] * getKnockback(),
                            way[1] * getKnockback(),
                            false,
                            getStatus(),
                            getStatusTicks(),
                            getDamageType());
                })
                .toList();
    }
}
