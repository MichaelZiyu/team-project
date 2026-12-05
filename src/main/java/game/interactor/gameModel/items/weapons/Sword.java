package game.interactor.gameModel.items.weapons;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.Sound;
import game.interactor.gameModel.entities.Entity;
import game.interactor.interactions.SlashAttack;
import game.settings.GameSettings;

/**
 * A one-handed sword, which hits harder than bare hands, and slashes through a fan in front of
 * its user, any of eight ways, aslant too, as the movement keys held point: the nearest one
 * there, or a bullet flying at them, which it strikes down. Each user waits a moment between
 * swings.
 */
public final class Sword extends MeleeWeapon {

    private final SlashLooks slashes = new SlashLooks();

    public Sword() {
        super(Sound.SWORD, GameSettings.SWORD_DAMAGE,
                GameSettings.SWORD_RANGE, GameSettings.SWORD_KNOCKBACK);
    }

    @Override
    public void loadTexture(LoadTextureBoundary loader) {
        super.loadTexture(loader);
        slashes.load(loader, getTexturePath(), getRange());
    }

    @Override
    protected void wield(Entity user) {
        if (cooldowns.isReady(user)) {
            super.wield(user);
        }
    }

    @Override
    protected void strike(Entity user) {
        cooldowns.start(user, GameSettings.SWORD_ATTACK_INTERVAL);
        double[] way = user.getStateMachine().getHeldWay();
        attack(user, new SlashAttack(getDamage(), getRange(),
                GameSettings.SWORD_SPREAD_DEGREES, getKnockback(), way[0], way[1]));
        slashes.show(user, way);
    }
}
