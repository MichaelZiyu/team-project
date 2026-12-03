package menu.use_case.create_world;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class WorldNamesTest {

  @Test
  void aBlankNameBecomesUntitledWorld() {
    assertEquals("Untitled World", WorldNames.clean(null));
    assertEquals("Untitled World", WorldNames.clean("   "));
  }

  @Test
  void aNameOfOnlyIllegalCharactersBecomesUntitledWorld() {
    assertEquals("Untitled World", WorldNames.clean("///"));
  }

  @Test
  void charactersFileNamesCannotHoldAreRemoved() {
    assertEquals("MyWorld", WorldNames.clean("  My:World? "));
    assertEquals("ab", WorldNames.clean("a\tb"));
    assertEquals("abcdefgh", WorldNames.clean("a/b\\c*d\"e<f>g|h"));
  }

  @Test
  void aFreeNameIsKept() {
    assertEquals("Untitled World", WorldNames.firstFree("Untitled World", List.of()));
  }

  @Test
  void aTakenNameGetsTheFirstFreeNumberIgnoringCase() {
    assertEquals("Untitled World (2)",
        WorldNames.firstFree("Untitled World", List.of("untitled world")));
    assertEquals("A (3)", WorldNames.firstFree("A", List.of("A", "A (2)")));
  }
}
