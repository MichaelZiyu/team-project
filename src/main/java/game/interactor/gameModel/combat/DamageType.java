package game.interactor.gameModel.combat;

/**
 * What kind of harm a hit does. Defense takes a number of hp off physical harm, though every
 * physical hit still takes at least one; magic resistance takes a share of magic harm.
 */
public enum DamageType {
    PHYSICAL,
    MAGIC;

    /**
     * Returns how much hp a hit of this kind takes from someone who resists it.
     *
     * @param damage how much hp the hit would take from someone who does not resist it
     * @param defense how many hp they take off every physical hit
     * @param magicResist what percentage of every magic hit they take off
     * @return the hp they lose: none for a hit that does no harm
     */
    public int against(int damage, int defense, int magicResist) {
        if (damage <= 0) {
            return 0;
        }
        return switch (this) {
            case PHYSICAL -> Math.max(1, damage - defense);
            case MAGIC -> damage * (100 - magicResist) / 100;
        };
    }
}
