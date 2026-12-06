package game.interactor.gameModel.entities;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.Skin;
import game.interactor.gameModel.core.PhysicsBody;
import game.interactor.gameModel.core.Sound;
import game.interactor.gameModel.core.Texture;
import game.interactor.gameModel.entityStates.EntityStateMachine;
import game.interactor.gameModel.entityStates.InWaterState;
import game.interactor.gameModel.entityStates.StatusState;
import game.interactor.gameModel.entityStates.StatusType;
import game.interactor.gameModel.entityStates.TargetLock;
import game.interactor.gameModel.systems.InteractiveSystem;
import game.interactor.gameModel.systems.inventorysystem.Inventory;
import game.interactor.gameModel.systems.systemBoundaries.Altitude;
import game.interactor.gameModel.combat.DamageType;
import game.interactor.gameModel.systems.systemBoundaries.Damageable;
import game.interactor.gameModel.systems.systemBoundaries.HitOutcome;
import game.interactor.gameModel.systems.systemBoundaries.StatusHolder;
import game.interactor.outputData.commands.SoundCommand;
import game.interactor.outputData.commands.StatusCommand;
import game.interactor.gameModel.core.GameSettings;
import java.io.Serializable;

/** Physics body with inventory, statistics and a movement/status state manager. */
public abstract class Entity extends PhysicsBody implements Serializable, Damageable, StatusHolder {
    private static final long serialVersionUID = 1L;

    protected EntityStats stats;

    String id;

    Inventory inventory;

    protected EntityStateMachine stateManager;

    private boolean dead;

    /** How another computer moves this entity; null while this computer decides about it. */
    private transient RemoteMotion remoteMotion;

    /** How high another computer says this entity is in the air; null while on the ground. */
    private transient Double remoteElevation;

    /** How many ticks are left until the next step is heard. */
    private transient int stepTicks;


    public Entity(EntityStats stats, String id, LoadTextureBoundary textureLoader) {
        this.stats = stats;
        this.id = id;
        this.stateManager = new EntityStateMachine(textureLoader);
        startInteracting();
    }

    /**
     * Lets other entities interact with this one. New entities already
     * do; one loaded from a save has to start again.
     */
    public final void startInteracting() {
        InteractiveSystem.register(this);
    }

    /** Ends this entity's interactions, because it died or left the world. */
    public final void stopInteracting() {
        InteractiveSystem.unregister(this);
    }

    /**
     * Starts the animation of attacking with an item the way the entity faces, standing still
     * until it is over. Does nothing if the entity cannot act, such as while already attacking.
     *
     * @param item the item's name
     * @return whether the attack started
     */
    public boolean startAttack(String item) {
        boolean started = stateManager.startAttack(item);
        applyMovementState();
        return started;
    }

    /**
     * Starts charging an item for a number of ticks, walking slowly, if the entity can act.
     * Started in the air, it hangs there instead, unable to walk, until the charge is let go of
     * or cancelled; there it may cut short an attack to start charging at once.
     *
     * @param spec how long it charges, how fast it walks meanwhile and which enemies it aims at
     * @param onCharged run once it is charged
     * @return whether the entity started charging
     */
    public boolean startCharging(String item, ChargeSpec spec, Runnable onCharged) {
        TargetLock lock = new TargetLock(
                this, () -> InteractiveSystem.findEnemies(this, spec.lockRange()),
                spec.prefersAir()
                        ? enemy -> enemy.getAltitude() == Altitude.AIR
                        : enemy -> true);
        boolean started = stateManager.startCharging(
                item, spec.ticks(), spec.walkingShare(), lock, !isOnGround(), onCharged);
        applyMovementState();
        return started;
    }

    /** Makes a sound, which everyone near hears, on every computer. */
    public void makeSound(Sound sound) {
        if (InteractiveSystem.isPresent(this)) {
            double[] location = getLocation();
            InteractiveSystem.announce(new SoundCommand(sound, getSkin(), location[0], location[1]));
        } else {
            InteractiveSystem.play(sound, getSkin(), this); // In a cave, where nobody else hears it.
        }
    }

    /**
     * Makes the sound of steps, each tick, while the entity walks.
     *
     * @param walking whether it walks on the ground now
     */
    public void soundSteps(boolean walking) {
        if (!walking) {
            stepTicks = 0;
        } else if (stepTicks > 0) {
            stepTicks--;
        } else {
            Sound step = getStepSound();
            if (step == null) {
                return;
            }
            // Every computer sees who walks, so there is no need to tell them.
            InteractiveSystem.play(step, getSkin(), this);
            stepTicks = stateManager.isRunning()
                    ? GameSettings.RUNNING_STEP_TICKS : GameSettings.STEP_TICKS;
        }
    }

    /** A charge that hovers holds its user in the air. */
    @Override
    protected boolean isHeldInAir() {
        return stateManager.isHovering();
    }

    /** Hurts the entity, less if something such as a shield protects it. */
    public void takeDamage(int damage) {
        if (damage > 0 && stats.getHp() > 0) {
            makeSound(stateManager.getDamageShare() < 1 ? Sound.BLOCK : Sound.HURT);
        }
        stats.takeDamage(damage * stateManager.getDamageShare());
    }

    /**
     * Takes a hit as the entity is now: parrying, it turns the hit back; while nothing can hurt
     * it, it ignores it; otherwise it is hurt as much as it does not resist, and put under the
     * hit's status unless it blocks it.
     */
    @Override
    public HitOutcome takeHit(int damage, DamageType type, StatusType inflicts, int inflictTicks) {
        if (stateManager.isParrying()) {
            makeSound(Sound.PARRY);
            parried();
            return HitOutcome.PARRIED;
        }
        if (stateManager.isInvincible()) {
            return HitOutcome.IGNORED;
        }
        boolean blocked = stateManager.getDamageShare() < 1;
        boolean wasAlive = isAlive();
        takeDamage(type.against(damage, getDefense(), getMagicResist()));
        if (inflicts != null && !blocked) {
            giveStatus(inflicts, inflictTicks);
        }
        return wasAlive && !isAlive() ? HitOutcome.KILLED : HitOutcome.HURT;
    }

    /** Rewards the entity for parrying a hit; most get nothing but the attacker stunned. */
    protected void parried() {
    }

    @Override
    public boolean isAlive() {
        return stats.getHp() > 0;
    }

    /** Returns how many hp the entity takes off every physical hit; it still loses at least 1. */
    public int getDefense() {
        return 0;
    }

    /** Returns what percentage of every magic hit the entity takes off. */
    public int getMagicResist() {
        return 0;
    }

    /** Returns how much experience killing the entity is worth: its maximum hp, usually. */
    @Override
    public int getKillExp() {
        return stats.getMaxHp();
    }

    @Override
    public void addStatus(StatusState status) {
        stateManager.addStatus(status);
        applyMovementState();
    }

    /**
     * Puts the entity under a status at once here, and tells every other computer to, as it
     * takes them a while to hear.
     *
     * @param type the kind of status
     * @param ticks how long it lasts
     */
    public void giveStatus(StatusType type, int ticks) {
        addStatus(type.create(ticks));
        InteractiveSystem.announce(new StatusCommand(type, getId(), ticks));
    }

    /** Jumps, unless something holds the entity in place. */
    @Override
    public void jump() {
        if (!stateManager.isHeldInPlace()) {
            boolean onGround = isOnGround();
            super.jump();
            if (onGround && !isOnGround()) {
                makeSound(getJumpSound());
            }
        }
    }

    /** Returns the sound of the entity's steps, or null for none. */
    protected Sound getStepSound() {
        return Sound.STEP;
    }

    /** Returns the sound of the entity jumping. */
    protected Sound getJumpSound() {
        return Sound.JUMP;
    }

    /**
     * Returns this entity's inventory, making an empty one if it has none yet (as in saves made
     * before inventories held anything).
     *
     * @return the inventory
     */
    public Inventory getInventory() {
        if (inventory == null) {
            inventory = new Inventory();
        }
        return inventory;
    }

    /** Returns what kind of entity this is. */
    public abstract EntityType getType();

    @Override
    public boolean isLocal() {
        return remoteMotion == null;
    }

    /**
     * Follows another computer, which decides about this entity from now on. The
     * first time, the entity appears where it is told; after that, it glides there.
     *
     * @param x the middle of its feet, in world pixels
     * @param y the bottom of its feet, in world pixels
     */
    public void follow(double x, double y) {
        if (remoteMotion == null) {
            remoteMotion = new RemoteMotion();
            setLocation(x, y);
        }
        remoteMotion.setTarget(x, y);
    }

    /**
     * Shows this entity as high as another computer reports, such as in the middle of a jump.
     *
     * @param elevation how high its feet are, in pixels; null to stand on the ground under it
     */
    public void followElevation(Double elevation) {
        remoteElevation = elevation;
    }

    /**
     * Shows the animation another computer reports, such as walking left or standing.
     *
     * @param animation the animation's folder name, such as "moveleft"
     */
    public void show(String animation) {
        if (!animation.equals(stateManager.getAnimationName())) {
            stateManager.setState(animation);
        }
    }

    /** Checks whether this entity has died. */
    public void updateDead() {
        dead = stats.getHp() == 0;
    }

    public boolean isDead() {
        return dead;
    }

    @Override
    /** Moves the entity before advancing movement and status animations. */
    public void tick() {
        if (isLocal()) {
            super.tick();
        } else {
            remoteMotion.move(this, stats.getWalkingSpeed() * stats.getRunCoefficient());
            // Their own computer moves them across; here they stand on the ground under them,
            // unless it says they are in the air.
            if (remoteElevation == null) {
                settle();
            } else {
                setElevation(remoteElevation);
            }
        }
        stateManager.setAirborne(!isOnGround());
        loseHp(); // Every tick a status lasts, before it runs out.
        stateManager.tick();
        if (isLocal() && stateManager.isHovering()
                && stateManager.getStatusTicksLeft(StatusType.INVINCIBLE) <= 1) {
            // Charging up where a hammer threw it: renewed until the charge is over, never
            // cutting a longer invincibility short.
            giveStatus(StatusType.INVINCIBLE, GameSettings.HOVER_INVINCIBLE_TICKS);
        }
        if (isInWater()) {
            // For the next tick only: given again every tick it is still in water.
            stateManager.addStatus(new InWaterState());
        }
        applyMovementState();
        if (InteractiveSystem.isPresent(this)) { // In a cave, it moves another way.
            soundSteps(isOnGround() && (stateManager.getHorizontalDirection() != 0
                    || stateManager.getVerticalDirection() != 0));
        }
    }

    /** Loses the hp its statuses take, such as to dark magic, unless nothing can hurt it. */
    private void loseHp() {
        double loss = stateManager.getHpLossPerTick();
        // Its own computer decides; the others are told its hp.
        if (loss > 0 && isLocal() && !stateManager.isInvincible()) {
            stats.takeDamage(loss);
        }
    }

    /**
     * Converts the current movement state into physical velocity.
     * Diagonal movement is normalized to maintain a constant speed.
     */
    protected final void applyMovementState() {
        double x = stateManager.getHorizontalDirection();
        double y = -stateManager.getVerticalDirection();

        double length = Math.hypot(x, y);

        if (length > 0) {
            x /= length;
            y /= length;
        }

        double speed = stats.getWalkingSpeed() * stateManager.getWalkingShare();
        setVelocity(new double[]{x * speed, y * speed});

        setVelocityCoefficient(stateManager.isRunning() ? stats.getRunCoefficient() : 1.0);
        setStatusSpeedCoefficient(stateManager.getStatusSpeedCoefficient());
    }

    /** Initializes the textures needed to display this entity. */
    public abstract void loadTexture();


    public void setTextureLoader(LoadTextureBoundary loader) {
        this.stateManager.setTextureLoader(loader);
    }

    @Override
    public String getId() {
        return id;
    }

    /** Returns the skin the entity is seen and heard with. Only players have others than this. */
    public Skin getSkin() {
        return Skin.DEFAULT;
    }

    /**
     * Returns whether the entity is hidden, such as under the ground: nothing is shown over it,
     * neither its statistics nor its statuses.
     */
    public boolean isConcealed() {
        return getAltitude() == Altitude.UNDERGROUND;
    }

    /** Returns what is written above the entity, over its statistics; null for nothing. */
    public String getNameTag() {
        return null;
    }

    public EntityStats getStats() {
        return stats;
    }

    /**
     * Returns the entity's movement and animation state, such as which
     * way it is trying to go.
     *
     * @return the entity's state machine
     */
    public EntityStateMachine getStateMachine() {
        return stateManager;
    }

    public Texture getTexture() {
        return stateManager.getTexture();
    }
}
