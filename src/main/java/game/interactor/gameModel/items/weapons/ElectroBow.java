package game.interactor.gameModel.items.weapons;

import game.interactor.gameModel.core.Sound;
import game.interactor.gameModel.combat.bullets.BulletType;
import game.interactor.gameModel.entities.ChargeSpec;
import game.interactor.gameModel.entities.Entity;
import game.interactor.gameModel.systems.InteractiveSystem;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.interactor.outputData.commands.SummonCommand;
import game.interactor.gameModel.core.GameSettings;

/**
 * An electromagnetic bow, which shoots an electromagnetic arrow once charged and let go of: it
 * sticks in whom it hits, or in the ground, and bursts into a blast a while later. The shot kicks
 * its user back the other way, and up into the air, wherever they are.
 */
public final class ElectroBow extends ChargedWeapon {

    private static final ChargeSpec CHARGE = new ChargeSpec(
            GameSettings.ELECTRO_BOW_CHARGE_TICKS, GameSettings.ELECTRO_BOW_CHARGE_WALKING_SHARE,
            GameSettings.ELECTRO_BOW_LOCK_RANGE, true);

    public ElectroBow() {
        super(Sound.ELECTRO_BOW_FIRE, GameSettings.ELECTRO_ARROW_DAMAGE,
                GameSettings.ELECTRO_ARROW_RANGE, GameSettings.ELECTRO_ARROW_KNOCKBACK,
                GameSettings.ELECTRO_BOW_ATTACK_INTERVAL, CHARGE);
    }

    @Override
    protected void wield(Entity user) {
        if (startCharging(user, () -> user.makeSound(Sound.ELECTRO_BOW_CHARGED))) {
            user.makeSound(Sound.ELECTRO_BOW_CHARGE);
        }
    }

    /** Shoots the arrow, which kicks its user back and up. */
    @Override
    protected void fire(Entity user, double x, double y, double[] way, InteractiveEntity target) {
        user.makeSound(Sound.ELECTRO_BOW_FIRE);
        InteractiveSystem.announce(new SummonCommand(
                BulletType.ELECTRO_ARROW, user.getId(), x, y, way[0], way[1]));
        user.knockBack(-way[0] * GameSettings.ELECTRO_BOW_RECOIL,
                -way[1] * GameSettings.ELECTRO_BOW_RECOIL);
        user.leap(GameSettings.ELECTRO_BOW_LEAP_HEIGHT);
    }

    @Override
    protected void strike(Entity user) {
        // It only ever shoots.
    }
}
