package game.interactor.gameModel.systems;

import game.interactor.gameModel.entityStates.Direction;
import game.interactor.outputData.HitCommand;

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
 */
public record SplashAttack(int damage, int range, int radius, double knockback)
        implements Attack {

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
                hits.add(hit(attacker, direction, target));
            }
        }
        return hits;
    }

    private HitCommand hit(
            InteractiveEntity attacker, Direction direction, InteractiveEntity target) {
        double x = direction.x();
        double y = direction.y();
        double distance = attacker.distanceTo(target);
        if (distance > 0) {
            x = (target.getLocation()[0] - attacker.getLocation()[0]) / distance;
            y = (target.getLocation()[1] - attacker.getLocation()[1]) / distance;
        }
        return new HitCommand(target.getId(), attacker.getId(), damage,
                x * knockback, y * knockback, target.getTeam() == Team.MOBS);
    }
}
