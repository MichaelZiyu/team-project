package game.interactor.gameModel.entityStates;

/**
 * Every animation an entity has, and the folder its images are in,
 * inside the entity's own texture folder.
 */
enum Animation {

    REST("rest"),
    MOVE_UP("moveforward"),
    MOVE_DOWN("movebackward"),
    MOVE_LEFT("moveleft"),
    MOVE_RIGHT("moveright"),
    ATTACK_UP("attackup"),
    ATTACK_DOWN("attackdown"),
    ATTACK_LEFT("attackleft"),
    ATTACK_RIGHT("attackright");

    private final String directory;

    Animation(String directory) {
        this.directory = directory;
    }

    String getDirectory() {
        return directory;
    }

    static Animation moving(Direction direction) {
        return switch (direction) {
            case UP -> MOVE_UP;
            case DOWN -> MOVE_DOWN;
            case LEFT -> MOVE_LEFT;
            case RIGHT -> MOVE_RIGHT;
        };
    }

    static Animation attacking(Direction direction) {
        return switch (direction) {
            case UP -> ATTACK_UP;
            case DOWN -> ATTACK_DOWN;
            case LEFT -> ATTACK_LEFT;
            case RIGHT -> ATTACK_RIGHT;
        };
    }
}
