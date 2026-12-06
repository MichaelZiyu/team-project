# Lightning Sync Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Visitors see the host's lightning strikes, at the same moment, with the same flash.

**Architecture:** `LightningFlash` plans each flash from a seed of its own and can follow another's lightning (`follow`); `WeatherLayer`/`FilterScene` pass that through; `World.getSky`/`applySky` carry it in the sky string; `GameController` sends the sky every loop.

**Tech Stack:** Java 26, JUnit 5, Maven (`JAVA_HOME=/opt/homebrew/opt/openjdk/libexec/openjdk.jdk/Contents/Home mvn -o`).

**Spec:** `docs/superpowers/specs/2026-12-03-lightning-sync-design.md`

## Global Constraints

- Sky format: `<timeOfDay>,<WEATHER>,<strikes>,<secondsUntilStrike>,<strikeSeed>,<upcomingSeed>`; two-part skies still accepted.
- One-player behaviour unchanged; server unchanged.

## Review Focus

1. A visitor joining mid-storm must not replay the host's earlier strikes. → Task 1 test `followingDoesNotReplayEarlierStrikes`.
2. A host strike arriving while the visitor's terrain is not ready waits, then strikes once. → Task 1 test `aFollowedStrikeWaitsUntilReady`.
3. Two host strikes between two of the visitor's loops both happen (count goes up by 2). → Task 1 test `twoStrikesAtOnceBothHappen` (strike once now, once more next ready update; the last uses the host's `strikeSeed`).
4. A malformed lightning part (`"0.5,RAIN,x,y,z,w"`) still applies time and weather and changes no lightning. → Task 2 test.
5. `Infinity` seconds (no storm) round-trips. → Task 2 test.

---

### Task 1: LightningFlash plans flashes from seeds and can follow

**Files:** Modify `src/main/java/game/interactor/gameModel/weather/LightningFlash.java`; Test `src/test/java/game/interactor/gameModel/weather/LightningFollowTest.java`

**Interfaces — Produces:**
- `long upcomingSeed()` — the seed the upcoming flash was planned from.
- `long strikeSeed()` — the seed the latest flash was planned from.
- `void follow(int strikes, double secondsUntilStrike, long strikeSeed, long upcomingSeed)` — from then on the lightning's own timer no longer strikes; the upcoming flash is the one planned from `upcomingSeed`; each rise in `strikes` (after the first call) owes one strike, made at the next `update` while ready.

- [ ] Tests: same seed ⇒ same flash (two lightnings, `follow` with host's `upcomingSeed`, then host strikes and visitor follows: `strikeAngle`, `strikeIntensity` and `brightness()` after equal updates match); visitor's own timer never strikes while following (active, long update, `strikeCount` unchanged); `followingDoesNotReplayEarlierStrikes`; `aFollowedStrikeWaitsUntilReady`; `twoStrikesAtOnceBothHappen`; `secondsUntilStrike` reports the host's countdown minus time passed.
- [ ] Run — FAIL. Implement: `planFlash(long seed)` using `new Random(seed)`; `upcomingSeed = random.nextLong()` each plan. Run — PASS. Commit "Plan each lightning flash from a seed, and let lightning follow another's".

### Task 2: Carry lightning in the sky

**Files:** Modify `WeatherLayer.java` (`lightningState()` → `int strikes, double secondsUntilStrike, long upcomingSeed` as a record `LightningState`; `followLightning(LightningState)`), `Filter.java` (pass-throughs), `World.java` (`getSky`, `applySky`); Test `src/test/java/game/interactor/WorldMultiplayerTest.java` (update) and `WorldLightningSyncTest.java`.

- [ ] Tests: host sky has 5 parts ending in its lightning; visitor `applySky(host.getSky())` then host `getFilter().weatherLayer().strikeLightning()` and visitor `applySky(host.getSky())` + `tick()`s ⇒ visitor's `strikeCount` rose by 1 and `strikeAngle` equals host's; two-part sky still applies time/weather; malformed lightning part applies time/weather only; `Infinity` round-trips. Update existing `"0.75,RAIN"` equality to a prefix check.
- [ ] Run — FAIL. Implement. Run — PASS. Commit "Share the host's lightning in the sky".

### Task 3: Send the sky every loop

**Files:** Modify `GameController.java` (`SKY_EVERY_LOOPS = 1`, doc); Test `GameControllerMultiplayerTest.java`.

- [ ] Test: host controller sends a `sky` on each of 3 loops. Run — FAIL. Implement. Run — PASS. Commit "Send the sky every game loop, so strikes arrive at once".

### Task 4: Full suite, diagram, try it

- [ ] Mark `LightningFlash`, `WeatherLayer`, `FilterScene`, `World` and `GameController` changes in `uml/sourcefile/InnerCA.drawio` as before (reset last PR's blue).
- [ ] `mvn -o test`: only `PlayerRenderingIntegrationTest` may fail. Launch two games, host a thunderstorm, join, watch strikes match.
