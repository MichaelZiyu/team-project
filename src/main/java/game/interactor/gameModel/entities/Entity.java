package game.interactor.gameModel.entities;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.Skin;
import game.interactor.gameModel.Sound;
import game.interactor.gameModel.Texture;
import game.interactor.gameModel.entityStates.EntityStateMachine;
import game.interactor.gameModel.entityStates.StatusState;
import game.interactor.gameModel.entityStates.TargetLock;
import game.interactor.gameModel.systems.inventorysystem.Inventory;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.interactor.gameModel.systems.InteractiveSystem;
import game.interactor.outputData.commands.SoundCommand;
import game.settings.GameSettings;


import java.io.Serializable;

/** Physics body with inventory, statistics and a movement/status state manager. */
public abstract class Entity extends PhysicsBody implements Serializable, InteractiveEntity {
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
     * Starts charging an item for a number of ticks, standing still, if the entity can act.
     *
     * @param lockRange how far away it aims at an enemy by itself, in pixels
     * @param onCharged run once it is charged
     * @return whether the entity started charging
     */
    public boolean startCharging(
            String item, int chargeTicks, double lockRange, Runnable onCharged) {
        TargetLock lock = new TargetLock(
                this, () -> InteractiveSystem.findEnemies(this, lockRange));
        boolean started = stateManager.startCharging(item, chargeTicks, lock, onCharged);
        applyMovementState();
        return started;
    }

    @Override
    public void makeSound(Sound sound) {
        if (isCollidable()) {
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
            // Every computer sees who walks, so there is no need to tell them.
            InteractiveSystem.play(Sound.STEP, getSkin(), this);
            stepTicks = stateManager.isRunning()
                    ? GameSettings.RUNNING_STEP_TICKS : GameSettings.STEP_TICKS;
        }
    }

    @Override
    public void takeDamage(int damage) {
        if (damage > 0 && stats.getHp() > 0) {
            makeSound(stateManager.getDamageShare() < 1 ? Sound.BLOCK : Sound.HURT);
        }
        stats.takeDamage(damage * stateManager.getDamageShare());
    }

    @Override
    public boolean isParrying() {
        return stateManager.isParrying();
    }

    @Override
    public boolean isInvincible() {
        return stateManager.isInvincible();
    }

    /** Does nothing: only players gain experience. */
    @Override
    public void gainExp(int amount) {
    }

    @Override
    public void addStatus(StatusState status) {
        stateManager.addStatus(status);
        applyMovementState();
    }

    /** Jumps, unless something holds the entity in place. */
    @Override
    public void jump() {
        if (!stateManager.isHeldInPlace()) {
            boolean onGround = isOnGround();
            super.jump();
            if (onGround && !isOnGround()) {
                makeSound(Sound.JUMP);
            }
        }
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
        stateManager.tick();
        applyMovementState();
        if (isCollidable()) { // In a cave, it moves another way.
            soundSteps(isOnGround() && (stateManager.getHorizontalDirection() != 0
                    || stateManager.getVerticalDirection() != 0));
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

        setVelocity(new double[]{
                x * stats.getWalkingSpeed(),
                y * stats.getWalkingSpeed()
        });

        setVelocityCoefficient(
                stateManager.isRunning()
                        ? stats.getRunCoefficient()
                        : 1.0
        );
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

    /** Returns what is written above the entity, over its statistics; null for nothing. */
    public String getNameTag() {
        return null;
    }

    @Override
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
