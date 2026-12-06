package game.interactor.gameModel.items.weapons;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.core.Sound;
import game.interactor.gameModel.entities.Entity;
import game.interactor.interactions.SlashAttack;
import game.interactor.gameModel.core.GameSettings;

/**
 * A one-handed sword, which hits harder than bare hands, and slashes through a fan in front of
 * its user, any of eight ways, aslant too, as the movement keys held point: the nearest one
 * there, or a bullet flying at them, which it strikes down.
 */
public final class Sword extends MeleeWeapon {

    private final SlashLooks slashes = new SlashLooks();

    public Sword() {
        super(Sound.SWORD, GameSettings.SWORD_DAMAGE,
                GameSettings.SWORD_RANGE, GameSettings.SWORD_KNOCKBACK,
                GameSettings.SWORD_ATTACK_INTERVAL);
    }

    @Override
    public void loadTexture(LoadTextureBoundary loader) {
        super.loadTexture(loader);
        slashes.load(loader, getTexturePath(), getRange(), getName() + "-slash");
    }

    @Override
    protected void strike(Entity user) {
        double[] way = user.getStateMachine().getHeldWay();
        attack(user, new SlashAttack(getDamage(), getRange(),
                GameSettings.SWORD_SPREAD_DEGREES, getKnockback(), way[0], way[1]));
        slashes.show(user, way);
    }
}
