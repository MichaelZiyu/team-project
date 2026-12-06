package game.interactor.gameModel.items.weapons;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.core.Sound;
import game.interactor.gameModel.core.Texture;
import game.interactor.gameModel.entities.ChargeSpec;
import game.interactor.gameModel.entities.Entity;
import game.interactor.gameModel.entityStates.EntityStateMachine;
import game.interactor.gameModel.entityStates.StatusType;
import game.interactor.gameModel.systems.InteractiveSystem;
import game.interactor.interactions.SplashAttack;
import game.interactor.gameModel.core.GameSettings;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * An old stone hammer, cracked all over, which hits the ground ahead and everyone around that
 * place: harder, and further around, when its user is in the air, whom it then throws back up high
 * to land on ground a jump does not reach. Thrown up so, its user cannot smash again until
 * landing, though they can charge a {@link ChargedWeapon} at once.
 *
 * <p>On the ground, the key charges it, gold running from its grip into the cracks of its head:
 * let go of early, it smashes as usual. Once charged in full, its cracks are filled with gold, and
 * it keeps the charge until a smash from the air uses it up: then that smash hits three times as
 * hard and stuns everyone it hits.
 */
public final class Hammer extends MeleeWeapon {

    /** Names the animations of charging it, the gold rising in it. */
    private static final String CHARGING = "hammercharge";
    /** Names the animations of smashing with it charged, its cracks filled with gold. */
    private static final String CHARGED = "chargedhammer";

    private static final ChargeSpec CHARGE = new ChargeSpec(
            GameSettings.HAMMER_CHARGE_TICKS, GameSettings.HAMMER_CHARGE_WALKING_SHARE, 0, false);

    /** Whose hammers are charged, as everyone shares this object. */
    private final Set<Entity> charged = Collections.newSetFromMap(new WeakHashMap<>());

    private Texture splash;
    private Texture jumpSplash;
    private Texture chargedTexture;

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
        InteractiveSystem.registerLook(splashLook(false), splash);
        InteractiveSystem.registerLook(splashLook(true), jumpSplash);
        chargedTexture = loader.loadTexture(
                getTexturePath() + "/charged", GameSettings.ITEM_SIZE, GameSettings.ITEM_SIZE);
    }

    private Texture loadSplash(LoadTextureBoundary loader, int radius) {
        return loader.loadTexture(getTexturePath() + "/splash", 2 * radius, 2 * radius);
    }

    @Override
    public void tick() {
        super.tick();
        if (chargedTexture != null) {
            chargedTexture.tick();
        }
    }

    /** Charged, its cracks are filled with gold. */
    @Override
    public Texture getTexture(Entity user) {
        return charged.contains(user) && chargedTexture != null
                ? chargedTexture : super.getTexture(user);
    }

    /** Returns whether a user's hammer is charged, for its smash from the air to use up. */
    public boolean isCharged(Entity user) {
        return charged.contains(user);
    }

    /**
     * The one melee weapon used in the air: it smashes down from a jump, though not again until
     * it lands from being thrown up.
     */
    @Override
    protected boolean usableInAir(Entity user) {
        return !user.isBouncing();
    }

    /** In the air it smashes down at once; on the ground the key charges it. */
    @Override
    protected void wield(Entity user) {
        if (!user.isOnGround()) {
            smash(user);
        } else if (user.startCharging(CHARGING, CHARGE, () -> {
            charged.add(user);
            user.makeSound(Sound.HAMMER_CHARGED);
        })) {
            user.makeSound(Sound.HAMMER_CHARGE);
        }
    }

    @Override
    public boolean isUsedRepeatedly() {
        return false;
    }

    /**
     * Smashes as the key is let go of before it is charged; once charged, it keeps the charge
     * instead.
     */
    @Override
    protected void letGo(Entity user) {
        EntityStateMachine state = user.getStateMachine();
        if (state.getAim() == null) {
            return; // It was not being charged, such as after a smash from the air.
        }
        boolean full = state.isCharged();
        state.cancelCharge();
        if (!full) {
            smash(user);
        }
    }

    /** Smashes, seen golden if it is charged. */
    private void smash(Entity user) {
        swing(user, charged.contains(user) ? CHARGED : getName());
    }

    /** Smashes the ground ahead; from the air, harder, using up its charge if it has one. */
    @Override
    protected void strike(Entity user) {
        boolean jumping = !user.isOnGround();
        boolean empowered = jumping && charged.remove(user);
        if (jumping) {
            user.makeSound(Sound.HAMMER_SMASH);
            user.bounce(GameSettings.HAMMER_BOUNCE_HEIGHT);
        }
        int damage = empowered ? GameSettings.CHARGED_HAMMER_DAMAGE
                : jumping ? GameSettings.HAMMER_JUMP_DAMAGE : getDamage();
        SplashAttack attack = new SplashAttack(damage, getRange(),
                jumping ? GameSettings.HAMMER_JUMP_SPLASH_RADIUS : GameSettings.HAMMER_SPLASH_RADIUS,
                getKnockback(),
                empowered ? StatusType.STUN : null,
                empowered ? GameSettings.CHARGED_HAMMER_STUN_TICKS : 0);
        attack(user, attack);

        double[] landing = attack.landingPlace(user, user.getStateMachine().getFacing());
        InteractiveSystem.showEverywhere(user, splashLook(jumping),
                landing[0], landing[1] + user.getGroundElevation());
    }

    /** Names its splash, from the air or not, as every computer is told to show it. */
    private String splashLook(boolean jumping) {
        return getName() + (jumping ? "-jumpsplash" : "-splash");
    }
}
