package game.interactor.interactions;

import game.interactor.gameModel.entityStates.Direction;
import game.interactor.gameModel.entityStates.StatusType;
import game.interactor.gameModel.systems.systemBoundaries.Collidable;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.interactor.gameModel.systems.systemBoundaries.Team;
import game.interactor.outputData.commands.HitCommand;

import java.util.ArrayList;
import java.util.List;

/**
 * An attack that lands ahead of the attacker and hits everyone around that place, knocking them
 * away from the attacker and throwing mobs into the air.
 *
 * @param damage how much hp it takes away
 * @param range how far ahead it lands, in pixels
 * @param radius how far around that place it reaches, in pixels
 * @param knockback how far it knocks its targets back, in pixels
 * @param inflicts the status it puts whom it hits under; null for none
 * @param inflictTicks how long that status lasts
 */
public record SplashAttack(int damage, int range, int radius, double knockback,
        StatusType inflicts, int inflictTicks) implements Attack {

    /** A splash that puts no one under a status. */
    public SplashAttack(int damage, int range, int radius, double knockback) {
        this(damage, range, radius, knockback, null, 0);
    }

    /** Returns where the attack lands, in world pixels. */
    public double[] landingPlace(Collidable attacker, Direction direction) {
        double[] feet = attacker.getLocation();
        return new double[]{feet[0] + direction.x() * range, feet[1] + direction.y() * range};
    }

    @Override
    public List<HitCommand> hit(
            InteractiveEntity attacker, Direction direction, List<InteractiveEntity> targets) {
        double[] landing = landingPlace(attacker, direction);
        List<HitCommand> hits = new ArrayList<>();
        for (InteractiveEntity target : targets) {
            double[] feet = target.getLocation();
            if (Math.hypot(feet[0] - landing[0], feet[1] - landing[1]) <= radius) {
                double[] away = attacker.directionTo(target);
                hits.add(new HitCommand(target.getId(), attacker.getId(), damage,
                        away[0] * knockback, away[1] * knockback,
                        target.getTeam() == Team.MOBS, inflicts, inflictTicks));
            }
        }
        return hits;
    }
}
