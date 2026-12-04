package game.interactor.outputData;

/**
 * What an attack does to a player. Every computer in the game is told,
 * and the one that decides what happens to the player carries it out.
 *
 * @param targetId the ID of the player it happens to
 * @param damage how much hp it takes away
 * @param knockbackX how far it knocks them to the right, in pixels
 * @param knockbackY how far it knocks them up, in pixels
 */
public record SystemCommand(
        String targetId, int damage, double knockbackX, double knockbackY) {

    /** Writes the command as text for the server, such as "1,48.0,0.0,p2". */
    public String format() {
        return damage + "," + knockbackX + "," + knockbackY + "," + targetId;
    }

    /**
     * Reads a command back.
     *
     * @param text a command as {@link #format} writes it
     * @return the command, or null if it is not one
     */
    public static SystemCommand parse(String text) {
        String[] parts = text.split(",", 4);
        if (parts.length != 4) {
            return null;
        }
        try {
            return new SystemCommand(
                    parts[3],
                    Integer.parseInt(parts[0]),
                    Double.parseDouble(parts[1]),
                    Double.parseDouble(parts[2]));
        } catch (NumberFormatException notACommand) {
            return null;
        }
    }

    /**
     * Returns the command with one player called by another ID: the server
     * does not know a player by the ID their own computer uses.
     */
    public SystemCommand rename(String from, String to) {
        return targetId.equals(from)
                ? new SystemCommand(to, damage, knockbackX, knockbackY)
                : this;
    }
}
