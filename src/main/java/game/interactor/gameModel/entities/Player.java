package game.interactor.gameModel.entities;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.Skin;
import game.interactor.gameModel.Sound;
import game.interactor.gameModel.entityStates.StatusState;
import game.interactor.gameModel.entityStates.StatusType;
import game.interactor.gameModel.systems.InteractiveSystem;
import game.interactor.gameModel.systems.inventorysystem.InventorySystem;
import game.interactor.gameModel.systems.inventorysystem.items.Item;
import game.interactor.gameModel.systems.systemBoundaries.Team;
import game.interactor.outputData.commands.StatusCommand;
import game.settings.GameSettings;

import java.io.IOException;
import java.io.ObjectInputStream;

/** A player: the one played on this computer, or another. */
public class Player extends Entity {
    private static final long serialVersionUID = 1L;

    /** Names the animation of gaining a level. */
    private static final String LEVEL_UP = "levelup";

    private Skin skin = Skin.DEFAULT;

    /** The item in hand. */
    private transient Item heldItem;

    private transient ShieldSkill shield;

    /** Whether the keys are held down: the system repeats their presses meanwhile. */
    private transient boolean attackHeld;
    private transient boolean shieldHeld;

    /** What the server calls this computer's player; null while not in multiplayer. */
    private transient String serverId;

    public Player(String id, LoadTextureBoundary textureLoader) {
        super(new EntityStats(
                GameSettings.PLAYER_HP,
                GameSettings.PLAYER_ATTACK,
                GameSettings.PLAYER_RUN_COEFFICIENT,
                GameSettings.PLAYER_WALKING_SPEED
        ), id, textureLoader);
        prepare();
    }

    private void readObject(ObjectInputStream input) throws IOException, ClassNotFoundException {
        input.defaultReadObject();
        if (skin == null) {
            skin = Skin.DEFAULT; // Saved before there were skins.
        }
        prepare();
    }

    /** Sets up everything that is not saved. */
    private void prepare() {
        shield = new ShieldSkill(stateManager);
        holdSelectedItem();
    }

    /** Takes what every player starts with, unless they already have something. */
    public void takeStartingItems() {
        InventorySystem.giveStartingItems(getInventory());
        holdSelectedItem();
    }

    /** Comes back to life at the world's origin, with full hp and under no status. */
    public void respawn() {
        stateManager.reset();
        prepare(); // The shield is no longer raised.
        stats.restore();
        setLocation(0, 0);
        setElevation(0); // On the ground there, however high it is.
        knockBack(0, 0);
        applyMovementState();
    }

    private void holdSelectedItem() {
        hold(getInventory().getSelectedItem());
    }

    /**
     * Takes an item in hand, such as the one another player's computer reports.
     *
     * @param item the item's name
     */
    public void hold(String item) {
        heldItem = InventorySystem.getItem(item);
    }

    public Item getHeldItem() {
        return heldItem;
    }

    @Override
    public void tick() {
        super.tick();
        shield.tick();
        if (isLocal()) {
            holdSelectedItem();
        }
    }

    /** Takes the item in a hotbar slot in hand. */
    public void selectSlot(int slot) {
        stateManager.cancelCharge();
        getInventory().selectSlot(slot);
        holdSelectedItem();
    }

    /** Uses the item in hand, such as attacking with a weapon. */
    public void attack() {
        boolean repeated = attackHeld;
        attackHeld = true;
        if (stateManager.canAct() && (!repeated || heldItem.isUsedRepeatedly())) {
            shield.lower();
            heldItem.use(this);
        }
    }

    /** Lets go of the item in hand, such as releasing a charged staff. */
    public void stopAttacking() {
        attackHeld = false;
        heldItem.release(this);
    }

    /** Changes the item in hand, such as a charged staff to keep its charge. */
    public void transformItem() {
        heldItem.transform(this);
    }

    public void raiseShield() {
        if (!shieldHeld && shield.raise()) {
            makeSound(Sound.SHIELD);
            applyMovementState();
        }
        shieldHeld = true;
    }

    public void lowerShield() {
        shieldHeld = false;
        shield.lower();
    }

    /** Gains experience. A new level comes with items, and a moment in which nothing hurts. */
    @Override
    public void gainExp(int amount) {
        int levels = stats.gainExp(amount);
        if (levels == 0) {
            return;
        }
        InventorySystem.giveLevelItems(getInventory(), levels);
        shield.lower();
        stateManager.perform(LEVEL_UP);
        makeSound(Sound.LEVEL_UP);
        // At once here, as it takes a while until every computer is told.
        addStatus(StatusType.INVINCIBLE.create());
        InteractiveSystem.announce(new StatusCommand(StatusType.INVINCIBLE, getId()));
    }

    @Override
    public void addStatus(StatusState status) {
        if (status.preventsActing()) {
            shield.lower();
        }
        super.addStatus(status);
    }

    public void setServerId(String serverId) {
        this.serverId = serverId;
    }

    /** Returns the player's ID on the server, which others are called by here too. */
    @Override
    public String getNameTag() {
        return isLocal() ? serverId : getId();
    }

    @Override
    public EntityType getType() {
        return EntityType.PLAYER;
    }

    @Override
    public Team getTeam() {
        return Team.PLAYERS;
    }

    @Override
    public int getWidth() {
        return GameSettings.PLAYER_WIDTH;
    }

    @Override
    public int getHeight() {
        return GameSettings.PLAYER_HEIGHT;
    }

    public void startMovingForward() {
        stateManager.startMovingForward();
    }

    public void stopMovingForward() {
        stateManager.stopMovingForward();
    }

    public void startMovingBackward() {
        stateManager.startMovingBackward();
    }

    public void stopMovingBackward() {
        stateManager.stopMovingBackward();
    }

    public void startMovingLeft() {
        stateManager.startMovingLeft();
    }

    public void stopMovingLeft() {
        stateManager.stopMovingLeft();
    }

    public void startMovingRight() {
        stateManager.startMovingRight();
    }

    public void stopMovingRight() {
        stateManager.stopMovingRight();
    }

    public void startRunning() {
        stateManager.startRunning();
    }

    public void stopRunning() {
        stateManager.stopRunning();
    }

    @Override
    public Skin getSkin() {
        return skin;
    }

    /** Changes the player's skin. Only the new skin's images are loaded, as they are needed. */
    public void setSkin(Skin skin) {
        if (this.skin != skin) {
            this.skin = skin;
            loadTexture();
        }
    }

    @Override
    /** Player texture-loading hook. */
    public void loadTexture() {
        stateManager.loadTexture(
                skin.getTexturePath(), getWidth(), getHeight()
        );
    }

}
