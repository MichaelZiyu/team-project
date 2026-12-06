package menu.usecase.createworld;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class WorldNamesTest {

  @Test
  void blankNameBecomesUntitledWorld() {
    assertEquals("Untitled World", WorldNames.clean(null));
    assertEquals("Untitled World", WorldNames.clean("   "));
  }

  @Test
  void nameOfOnlyIllegalCharactersBecomesUntitledWorld() {
    assertEquals("Untitled World", WorldNames.clean("///"));
  }

  @Test
  void charactersFileNamesCannotHoldAreRemoved() {
    assertEquals("MyWorld", WorldNames.clean("  My:World? "));
    assertEquals("ab", WorldNames.clean("a\tb"));
    assertEquals("abcdefgh", WorldNames.clean("a/b\\c*d\"e<f>g|h"));
  }

  @Test
  void freeNameIsKept() {
    assertEquals("Untitled World", WorldNames.firstFree("Untitled World", List.of()));
  }

  @Test
  void takenNameGetsTheFirstFreeNumberIgnoringCase() {
    assertEquals("Untitled World (2)",
        WorldNames.firstFree("Untitled World", List.of("untitled world")));
    assertEquals("A (3)", WorldNames.firstFree("A", List.of("A", "A (2)")));
  }
}
