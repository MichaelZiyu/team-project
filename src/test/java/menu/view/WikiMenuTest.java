package menu.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Image;
import java.awt.image.BufferedImage;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The wiki: a category opens its list, an entry its page. */
class WikiMenuTest {

  private static final class Counting implements WikiMenu.Picture {
    int advanced;

    @Override
    public Image image() {
      return new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB);
    }

    @Override
    public void advance() {
      advanced++;
    }
  }

  private static WikiMenu.Entry entry(String title) {
    return new WikiMenu.Entry(title, new Counting(),
        List.of(new WikiMenu.Stat("Damage", "6")),
        List.of(new WikiMenu.Section("How to use", "Press J.")));
  }

  @Test
  void aCategoryListsItsEntriesAndAnEntryShowsItsPage() {
    boolean[] back = {false};
    WikiMenu wiki = new WikiMenu(60, () -> back[0] = true);
    WikiMenu.Entry sword = entry("Sword");
    WikiMenu.Category weapons = new WikiMenu.Category("Weapons", List.of(sword, entry("Hammer")));
    WikiMenu.Category manual = new WikiMenu.Category("Operations", List.of(entry("Moving")));
    wiki.show(manual, List.of(weapons, new WikiMenu.Category("Mobs", List.of(entry("Zombie")))));
    assertEquals(3, wiki.categories().size());
    assertSame(manual, wiki.categories().getFirst(), "the manual always comes first");
    assertTrue(wiki.showsEntries(), "and is opened at once");
    assertNull(wiki.shownEntry(), "with no page shown yet");

    wiki.openCategory(weapons);
    assertTrue(wiki.showsEntries());
    wiki.openEntry(sword);
    assertSame(sword, wiki.shownEntry());

    wiki.show(manual, List.of(weapons));
    assertNull(wiki.shownEntry(), "filled again, it starts over");
    assertFalse(back[0]);
  }
}
