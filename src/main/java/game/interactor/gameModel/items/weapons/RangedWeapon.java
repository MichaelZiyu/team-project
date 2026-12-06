package game.interactor.gameModel.items.weapons;

import game.interactor.gameModel.core.Sound;
import game.interactor.gameModel.entities.Entity;

/**
 * A weapon that reaches far, carried at hand on its user's left. It is not used in an ordinary
 * jump, but it is while its user is thrown up by a hammer: then they may cut the hammer's attack
 * short to use it at once.
 */
public abstract class RangedWeapon extends Weapon {

    /**
     * Creates a ranged weapon.
     *
     * @param sound the sound of striking with it, if it strikes
     * @param damage how much hp it takes away
     * @param range how far its strike reaches, in pixels
     * @param attackInterval how many ticks its user waits after an attack is over
     * @param knockback how far its strike knocks its targets back, in pixels
     */
    protected RangedWeapon(Sound sound, int damage, int range, double knockback,
            int attackInterval) {
        super(sound, damage, range, knockback, attackInterval);
    }

    @Override
    public final WeaponKind getKind() {
        return WeaponKind.RANGED;
    }

    /** Usable in the air only by one thrown up by a hammer. */
    @Override
    protected boolean usableInAir(Entity user) {
        return user.isBouncing();
    }
}
