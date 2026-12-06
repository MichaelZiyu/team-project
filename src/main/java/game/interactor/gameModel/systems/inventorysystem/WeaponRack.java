package game.interactor.gamemodel.systems.inventorysystem;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/** The weapons of one kind a player has, in order, and which of them they carry at hand. */
public final class WeaponRack implements Serializable {
  private static final long serialVersionUID = 1L;

  private final List<String> weapons = new ArrayList<>();
  private int chosen;

  /** Puts a weapon at the end of the rack, unless it is there already. */
  public void add(String weapon) {
    if (!weapons.contains(weapon)) {
      weapons.add(weapon);
    }
  }

  /**
   * Returns whether the rack holds a weapon.
   *
   * @param weapon the weapon's name
   * @return true if it is on the rack
   */
  public boolean contains(String weapon) {
    return weapons.contains(weapon);
  }

  /** Returns the weapons, in order. */
  public List<String> getWeapons() {
    return List.copyOf(weapons);
  }

  /**
   * Carries another of the weapons at hand.
   *
   * @param index which, from 0
   * @return whether there is one there; if not, the one at hand stays
   */
  public boolean choose(int index) {
    if (index < 0 || index >= weapons.size()) {
      return false;
    }
    chosen = index;
    return true;
  }

  /** Carries the next of the weapons at hand, after the last the first. */
  public void chooseNext() {
    if (!weapons.isEmpty()) {
      chosen = (chosen + 1) % weapons.size();
    }
  }

  /** Returns the weapon at hand, or null if the rack is empty. */
  public String getChosen() {
    return weapons.isEmpty() ? null : weapons.get(chosen);
  }
}
