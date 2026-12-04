package menu.use_case.create_world;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SeedsTest {

  @Test
  void aBlankSeedIsRandom() {
    assertEquals(7L, Seeds.parse("", () -> 7L));
    assertEquals(7L, Seeds.parse(null, () -> 7L));
  }

  @Test
  void aWholeNumberIsUsedAsItIs() {
    assertEquals(123L, Seeds.parse("123", () -> 0L));
    assertEquals(-5L, Seeds.parse("-5", () -> 0L));
    assertEquals(42L, Seeds.parse(" 42 ", () -> 0L));
  }

  @Test
  void otherTextBecomesItsHash() {
    assertEquals("hello".hashCode(), Seeds.parse("hello", () -> 0L));
    assertEquals("99999999999999999999".hashCode(),
        Seeds.parse("99999999999999999999", () -> 0L));
  }
}
