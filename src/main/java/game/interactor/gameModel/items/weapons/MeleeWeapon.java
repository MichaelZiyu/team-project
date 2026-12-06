package game.interactor.gameModel.items.weapons;

import game.interactor.gameModel.core.Sound;
import game.interactor.gameModel.entities.Entity;

/**
 * A weapon that strikes close by, carried at hand on its user's right. It is not used in the
 * air, unless it {@link #usableInAir says otherwise}.
 */
public abstract class MeleeWeapon extends Weapon {

    /**
     * Creates a melee weapon.
     *
     * @param sound the sound of attacking with it
     * @param damage how much hp it takes away
     * @param range how far ahead it reaches, in pixels
     * @param attackInterval how many ticks its user waits after an attack is over
     * @param knockback how far it knocks its targets back, in pixels
     */
    protected MeleeWeapon(Sound sound, int damage, int range, double knockback,
            int attackInterval) {
        super(sound, damage, range, knockback, attackInterval);
    }

    @Override
    public final WeaponKind getKind() {
        return WeaponKind.MELEE;
    }

    /** Most melee weapons are not used in the air at all. */
    @Override
    protected boolean usableInAir(Entity user) {
        return false;
    }
}
