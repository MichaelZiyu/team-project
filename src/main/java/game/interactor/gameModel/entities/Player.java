package game.interactor.gameModel.entities;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.Skin;
import game.interactor.gameModel.Sound;
import game.interactor.gameModel.entityStates.StatusState;
import game.interactor.gameModel.entityStates.StatusType;
import game.interactor.gameModel.systems.InteractiveSystem;
import game.interactor.gameModel.items.UsableItem;
import game.interactor.gameModel.items.weapons.Weapon;
import game.interactor.gameModel.items.weapons.WeaponKind;
import game.interactor.gameModel.systems.inventorysystem.Arsenal;
import game.interactor.gameModel.systems.inventorysystem.Inventory;
import game.interactor.gameModel.systems.inventorysystem.InventorySystem;
import game.interactor.gameModel.systems.inventorysystem.Wielding;
import game.interactor.gameModel.systems.systemBoundaries.Altitude;
import game.interactor.gameModel.systems.systemBoundaries.Team;
import game.interactor.outputData.commands.StatusCommand;
import game.settings.GameSettings;

import java.io.IOException;
import java.io.ObjectInputStream;

/** A player: the one played on this computer, or another. */
public class Player extends Entity implements SkinWearer {
    private static final long serialVersionUID = 1L;

    /** Names the animation of gaining a level. */
    private static final String LEVEL_UP = "levelup";

    private Skin skin = Skin.DEFAULT;

    /** This computer's player's weapons; another's are known only by what they carry. */
    private Arsenal arsenal = new Arsenal();

    /** What the player carries at hand, as everyone sees it. */
    private transient Wielding wielding = Wielding.BARE_HANDS;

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
        if (arsenal == null) {
            arsenal = new Arsenal(); // Saved before weapons were kept apart; its own come in.
        }
        wielding = Wielding.BARE_HANDS;
        prepare();
    }

    /** Sets up everything that is not saved. */
    private void prepare() {
        shield = new ShieldSkill(stateManager);
        takeUpFromArsenal();
    }

    /** Takes what every player starts with, unless they already have something. */
    public void takeStartingItems() {
        InventorySystem.giveStartingItems(getInventory(), arsenal);
        takeUpFromArsenal();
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

    /** Returns this computer's player's weapons. */
    public Arsenal getArsenal() {
        return arsenal;
    }

    /** Carries what the arsenal has at hand; a charge stops if the weapon in hand changes. */
    private void takeUpFromArsenal() {
        Wielding next = arsenal.getWielding();
        if (!next.held().equals(wielding.held())) {
            stateManager.cancelCharge();
        }
        wield(next);
    }

    /**
     * Carries weapons at hand, such as what another player's computer reports.
     *
     * @param wielding the weapons, and which is in hand
     */
    public void wield(Wielding wielding) {
        this.wielding = wielding;
    }

    /** Returns what the player carries at hand. */
    public Wielding getWielding() {
        return wielding;
    }

    /** Returns the weapon in hand, or bare hands. */
    public Weapon getHeldItem() {
        return InventorySystem.getWeapon(wielding.held());
    }

    /**
     * Takes the weapon of a kind carried at hand in hand, such as the ranged one; with that kind
     * in hand already, the next of that kind.
     */
    public void takeUp(WeaponKind kind) {
        arsenal.takeUp(kind);
        takeUpFromArsenal();
    }

    /**
     * Carries another weapon of a kind at hand and takes it in hand. With no weapon there, it
     * takes the one of that kind it carries in hand anyway.
     *
     * @param index which of the weapons of that kind, from 0
     */
    public void takeUp(WeaponKind kind, int index) {
        arsenal.takeUp(kind, index);
        takeUpFromArsenal();
    }

    /**
     * Uses the item in a hotbar slot straight away, such as drinking a potion, leaving the weapon
     * in hand. An empty slot, or an item that cannot be used so, does nothing.
     *
     * @param slot the slot, from 0 (leftmost)
     */
    public void useSlot(int slot) {
        Inventory inventory = getInventory();
        if (InventorySystem.getItem(inventory.getStack(slot).item()) instanceof UsableItem item
                && item.useBy(this)) {
            inventory.remove(slot, 1);
        }
    }

    @Override
    public void tick() {
        super.tick();
        shield.tick();
    }

    /**
     * Uses the weapon in hand. Thrown up by a hammer, the player may cut its attack short to use
     * another weapon at once; the weapon itself refuses to be used in the air if it cannot be.
     */
    public void attack() {
        boolean repeated = attackHeld;
        attackHeld = true;
        if (stateManager.canStartUsing(isBouncing())
                && (!repeated || getHeldItem().isUsedRepeatedly())) {
            shield.lower();
            getHeldItem().use(this);
        }
    }

    /** Lets go of the item in hand, such as releasing a charged staff. */
    public void stopAttacking() {
        attackHeld = false;
        getHeldItem().release(this);
    }

    /** Changes the item in hand, such as a charged staff to keep its charge. */
    public void transformItem() {
        getHeldItem().transform(this);
    }

    /**
     * Rewards a parry: first nothing can hurt the player and every harmful status is purified,
     * for a moment; then the parry ends at once, and the shield is ready to raise again.
     */
    @Override
    public void parried() {
        for (StatusType reward : new StatusType[]{StatusType.INVINCIBLE, StatusType.PURIFY}) {
            // At once here, as it takes a while until every computer is told.
            addStatus(reward.create(GameSettings.PARRY_REWARD_TICKS));
            InteractiveSystem.announce(
                    new StatusCommand(reward, getId(), GameSettings.PARRY_REWARD_TICKS));
        }
        shield.endParried();
        applyMovementState();
    }

    /**
     * A player in the air, such as jumping, is out of reach of every blow from the ground: only
     * bullets hit them there, and they pass over whoever is on it.
     */
    @Override
    public Altitude getAltitude() {
        return isOnGround() ? Altitude.GROUND : Altitude.AIR;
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
    @Override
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

    @Override
    public int getDefense() {
        return GameSettings.PLAYER_DEFENSE;
    }

    @Override
    public int getMagicResist() {
        return GameSettings.PLAYER_MAGIC_RESIST;
    }
}
