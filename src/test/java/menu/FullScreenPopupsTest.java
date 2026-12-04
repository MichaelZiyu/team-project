package menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import javax.swing.PopupFactory;
import org.junit.jupiter.api.Test;

class FullScreenPopupsTest {

  @Test
  void inFullScreenDropdownsAreDrawnInsideTheWindowAndAfterwardsAsBefore() {
    PopupFactory before = PopupFactory.getSharedInstance();
    try {
      FullScreenPopups.use(true);
      // Swing's own factory draws a popup inside the window when it fits there.
      assertEquals(PopupFactory.class, PopupFactory.getSharedInstance().getClass());
      FullScreenPopups.use(false);
      assertSame(before, PopupFactory.getSharedInstance());
    } finally {
      PopupFactory.setSharedInstance(before);
    }
  }

  @Test
  void turningFullScreenOnTwiceStillRestoresTheOriginal() {
    PopupFactory before = PopupFactory.getSharedInstance();
    try {
      FullScreenPopups.use(true);
      FullScreenPopups.use(true);
      FullScreenPopups.use(false);
      assertSame(before, PopupFactory.getSharedInstance());
    } finally {
      PopupFactory.setSharedInstance(before);
    }
  }
}
