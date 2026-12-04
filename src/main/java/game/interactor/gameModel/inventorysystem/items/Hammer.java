package game.interactor.gameModel.inventorysystem.items;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.Texture;
import game.interactor.gameModel.entities.Entity;
import game.interactor.gameModel.systems.Effect;
import game.interactor.gameModel.systems.InteractiveSystem;
import game.interactor.gameModel.systems.SplashAttack;
import game.settings.GameSettings;

/** A heavy hammer, which hits the ground ahead and everyone around that place. */
public final class Hammer extends Weapon {

    private Texture splash;

    public Hammer() {
        super(GameSettings.HAMMER_DAMAGE,
                GameSettings.PLAYER_ATTACK_RANGE,
                GameSettings.HAMMER_KNOCKBACK);
    }

    @Override
    public void loadTexture(LoadTextureBoundary loader) {
        super.loadTexture(loader);
        int size = 2 * GameSettings.HAMMER_SPLASH_RADIUS;
        splash = loader.loadTexture(getTexturePath() + "/splash", size, size);
    }

    @Override
    protected void strike(Entity user) {
        SplashAttack attack = new SplashAttack(
                getDamage(), getRange(), GameSettings.HAMMER_SPLASH_RADIUS, getKnockback());
        attack(user, attack);

        double[] landing = attack.landingPlace(user, user.getStateMachine().getFacing());
        InteractiveSystem.show(
                new Effect(splash.copy(), landing[0], landing[1] + user.getElevation()));
    }
}
