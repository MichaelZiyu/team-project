package game.interactor.gameModel.items.weapons;

/** Whether a weapon strikes close by or reaches far: a player carries one of each at hand. */
public enum WeaponKind {
    /** Fired or thrown from afar; it floats on its user's left. */
    RANGED,
    /** Swung close by; it floats on its user's right. */
    MELEE
}
