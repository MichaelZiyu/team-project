package game.interactor.interactions;

import game.interactor.gameModel.systems.systemBoundaries.Altitude;
import game.interactor.gameModel.combat.bullets.BulletType;
import game.interactor.gameModel.entityStates.Direction;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.interactor.outputData.commands.SummonCommand;

import java.awt.geom.Rectangle2D;
import java.util.List;

/**
 * An attack that summons a bullet right at the nearest of those ahead, where it explodes at once.
 *
 * @param bullet the kind of bullet
 * @param range how far ahead it reaches, in pixels
 */
public record SummonAttack(BulletType bullet, int range) implements Attack {

    /** Its bullet appears at the target, so it reaches those in the air too. */
    @Override
    public boolean reaches(Altitude altitude) {
        return altitude != Altitude.UNDERGROUND;
    }

    @Override
    public List<SummonCommand> hit(
            InteractiveEntity attacker, Direction direction, List<InteractiveEntity> targets) {
        SweepAttack ahead = new SweepAttack(0, range, 0);
        return StrikeAttack.findNearest(attacker, direction, ahead, targets).stream()
                .map(target -> summonAt(target, attacker))
                .toList();
    }

    /**
     * Summons the bullet on the attacker's side of a target, as it is drawn, which is so knocked
     * away from them.
     */
    private SummonCommand summonAt(InteractiveEntity target, InteractiveEntity attacker) {
        double[] away = attacker.directionTo(target);
        Rectangle2D body = target.getSeenBox();
        return new SummonCommand(
                bullet,
                attacker.getId(),
                body.getCenterX() - away[0] * target.getWidth() / 2,
                body.getCenterY() - away[1] * target.getWidth() / 2,
                away[0],
                away[1]);
    }
}
