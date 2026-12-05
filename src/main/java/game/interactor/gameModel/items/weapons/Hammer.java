package game.interactor.gameModel.items.weapons;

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
 * around, when its user is in the air, whom it then throws back up high to land on ground a jump
 * does not reach. Thrown up so, its user cannot smash again until landing, though they can charge
 * a {@link ChargedWeapon} at once.
 */
public final class Hammer extends MeleeWeapon {

    private Texture splash;
    private Texture jumpSplash;

    public Hammer() {
        super(Sound.HAMMER,
                GameSettings.HAMMER_DAMAGE,
                GameSettings.PLAYER_ATTACK_RANGE,
                GameSettings.HAMMER_KNOCKBACK,
                GameSettings.HAMMER_ATTACK_INTERVAL);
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

    /**
     * The one melee weapon used in the air: it smashes down from a jump, though not again until
     * it lands from being thrown up.
     */
    @Override
    protected boolean usableInAir(Entity user) {
        return !user.isBouncing();
    }

    @Override
    protected void strike(Entity user) {
        boolean jumping = !user.isOnGround();
        if (jumping) {
            user.makeSound(Sound.HAMMER_SMASH);
            user.bounce(GameSettings.HAMMER_BOUNCE_HEIGHT);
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
