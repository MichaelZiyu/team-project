package game.interactor.gameModel.systems.systemBoundaries;

/** Whose side an entity is on. */
public enum Team {
    PLAYERS,
    MOBS;

    /** Returns whether this side's attacks hurt another: players hurt anyone, mobs only players. */
    public boolean canHurt(Team other) {
        return this == PLAYERS || other == PLAYERS;
    }
}
