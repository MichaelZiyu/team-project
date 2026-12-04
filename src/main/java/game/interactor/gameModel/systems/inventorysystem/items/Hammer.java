package game.interactor.gameModel.systems.inventorysystem.items;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.Sound;
import game.interactor.gameModel.Texture;
import game.interactor.gameModel.entities.Entity;
import game.interactor.gameModel.Effect;
import game.interactor.gameModel.systems.InteractiveSystem;
import game.interactor.interactions.SplashAttack;
import game.settings.GameSettings;

/**
 * A heavy hammer, which hits the ground ahead and everyone around that place: harder, and further
 * around, when its user is in the air.
 */
public final class Hammer extends Weapon {

    private Texture splash;
    private Texture jumpSplash;

    public Hammer() {
        super(Sound.HAMMER,
                GameSettings.HAMMER_DAMAGE,
                GameSettings.PLAYER_ATTACK_RANGE,
                GameSettings.HAMMER_KNOCKBACK);
    }

    @Override
    public void loadTexture(LoadTextureBoundary loader) {
        super.loadTexture(loader);
        splash = loadSplash(loader, GameSettings.HAMMER_SPLASH_RADIUS);
        jumpSplash = loadSplash(loader, GameSettings.HAMMER_JUMP_SPLASH_RADIUS);
    }

    private Texture loadSplash(LoadTextureBoundary loader, int radius) {
        return loader.loadTexture(getTexturePath() + "/splash", 2 * radius, 2 * radius);
    }

    @Override
    protected void strike(Entity user) {
        boolean jumping = !user.isOnGround();
        if (jumping) {
            user.makeSound(Sound.HAMMER_SMASH);
        }
        SplashAttack attack = new SplashAttack(
                jumping ? GameSettings.HAMMER_JUMP_DAMAGE : getDamage(),
                getRange(),
                jumping ? GameSettings.HAMMER_JUMP_SPLASH_RADIUS : GameSettings.HAMMER_SPLASH_RADIUS,
                getKnockback());
        attack(user, attack);

        double[] landing = attack.landingPlace(user, user.getStateMachine().getFacing());
        InteractiveSystem.show(new Effect(
                (jumping ? jumpSplash : splash).copy(),
                landing[0], landing[1] + user.getGroundElevation()));
    }
}
