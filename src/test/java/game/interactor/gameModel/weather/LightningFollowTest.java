package game.interactor.gameModel.weather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class LightningFollowTest {

  /** A host's lightning in a storm, and a visitor's that follows it. */
  private final LightningFlash host = new LightningFlash(1);
  private final LightningFlash visitor = new LightningFlash(99);

  {
    host.setActive(true);
    host.setReady(true);
    visitor.setActive(true);
    visitor.setReady(true);
  }

  private void tell() {
    visitor.follow(host.strikeCount(), host.secondsUntilStrike(), host.strikeSeed(),
        host.upcomingSeed());
  }

  @Test
  void aFollowedStrikeIsTheHostsFlash() {
    tell();
    host.strikeNow();
    tell();
    visitor.update(0);
    assertEquals(1, visitor.strikeCount());
    assertEquals(host.strikeAngle(), visitor.strikeAngle());
    assertEquals(host.strikeIntensity(), visitor.strikeIntensity());
    for (int frame = 0; frame < 30; frame++) {
      host.update(1.0 / 60);
      visitor.update(1.0 / 60);
      assertEquals(host.brightness(), visitor.brightness(), 1e-12);
    }
  }

  @Test
  void whileFollowingItsOwnTimerNeverStrikes() {
    tell();
    for (int frame = 0; frame < 60 * 120; frame++) {
      visitor.update(1.0 / 60);
    }
    assertEquals(0, visitor.strikeCount());
  }

  @Test
  void followingDoesNotReplayEarlierStrikes() {
    host.strikeNow();
    host.strikeNow();
    tell();
    visitor.update(0);
    assertEquals(0, visitor.strikeCount());
  }

  @Test
  void aFollowedStrikeWaitsUntilReady() {
    tell();
    host.strikeNow();
    visitor.setReady(false);
    tell();
    visitor.update(0.1);
    assertEquals(0, visitor.strikeCount());
    visitor.setReady(true);
    visitor.update(0);
    assertEquals(1, visitor.strikeCount());
    visitor.update(0);
    assertEquals(1, visitor.strikeCount());
  }

  @Test
  void twoStrikesAtOnceBothHappen() {
    tell();
    host.strikeNow();
    host.strikeNow();
    tell();
    visitor.update(0);
    visitor.update(0);
    assertEquals(2, visitor.strikeCount());
    assertEquals(host.strikeAngle(), visitor.strikeAngle());
  }

  @Test
  void theCountdownIsTheHostsLessTheTimeSince() {
    visitor.follow(0, 5.0, 0, host.upcomingSeed());
    visitor.update(2.0);
    assertEquals(3.0, visitor.secondsUntilStrike(), 1e-9);
  }

  @Test
  void theUpcomingFlashIsTheHosts() {
    tell();
    assertEquals(host.upcomingAngle(), visitor.upcomingAngle());
    assertEquals(host.upcomingIntensity(), visitor.upcomingIntensity());
  }
}
