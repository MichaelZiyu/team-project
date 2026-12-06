package game.interactor.gameModel.systems.systemBoundaries;

/** What a hit did to whom it hit, as far as anyone else need know. */
public enum HitOutcome {
    /** It turned the hit back on whoever made it, who is to be stunned. */
    PARRIED,
    /** Nothing happened to it, as while nothing can hurt it. */
    IGNORED,
    /** It was hurt, and is to be knocked back. */
    HURT,
    /** It was hurt, and died of it: whoever made the hit is to be rewarded. */
    KILLED
}
