package game.interactor.gamemodel.entities;

import game.interactor.gamemodel.Skin;

/**
 * An entity that looks like a player in one of the players' skins, which every computer shows it
 * in. Changing its skin loads only the new skin's images, as they are needed; images read once
 * are kept, so changing back reads nothing again.
 */
public interface SkinWearer {

  /** Returns the skin it wears. */
  Skin getSkin();

  /** Puts it in a skin. */
  void setSkin(Skin skin);
}
