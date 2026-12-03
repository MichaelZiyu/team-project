# Multiplayer in the game

## Intent

Make the game use the many-worlds server: switching on **Activate multiplayer** in the M menu
offers your world; the title screen's **Multiplayer** screen lists the worlds and joins one; a
visitor plays in the host's world (its seed, time and weather) as someone whose game is not saved;
everyone sees everyone else move, with the right animations; when the host leaves, visitors go back
to the Multiplayer screen.

## Decisions (Jimmy: "A", and "go for it")

- A player's state is **Michael's `WorldState` format**: one string per player,
  `<x>-<y>,<animation>`, such as `1.0-130.5,moveleft`; the animation is the state machine's
  animation folder name. `WorldState` is filled in, and `EntityStateMachine.setState(String)`,
  an empty stub of his, is filled in to show an animation. (Heads-up to Michael; his attack branch
  rewrites `EntityStateMachine`, so the two will need merging.)
- The server is the many-worlds server (`feature/server-worlds`), on `teach.cs.utoronto.ca` at a
  port set once in `Main` (`MULTIPLAYER_HOST`, `MULTIPLAYER_PORT`).
- The server's player IDs name everyone; the game leaves its own entry out of what it applies.
- The host sends its time of day and weather, `<timeOfDay>,<WEATHER>`, about once a second;
  visitors follow it.
- Built on `feature/ingame-menu` with `feature/server-worlds` merged in; reuses the other-player
  code from `feature/multiplayer-sync` (gliding `RemotePlayer`, `World.synchronize`).

## Plan (each step test-first)

1. **The wire.** `ServerInputBoundary` gains `sendText(String)` and
   `setMessageListener(Consumer<String>)`, so text goes both ways. A new
   `game.serverAccess.MultiplayerSession` speaks the server's messages over it: `host`, `list`,
   `join`, `state`, `sky`, `leave` out; `welcome`, `hosted`, `worlds`, `joined`, `world`,
   `closed`, `error` in, to a `MultiplayerSession.Listener`. It keeps the newest world state, minus
   the player's own entry, for the game loop to take.
2. **The format.** `WorldState` holds `playerId -> "<x>-<y>,<animation>"`, built from entities
   (`addEntity`) and read back as `PlayerState(x, y, animation)`; negative coordinates read back
   correctly. `EntityStateMachine.getAnimationName()` and `setState(String)`.
3. **The world.** `RemotePlayer` (from `feature/multiplayer-sync`) glides to each position and
   shows the animation it is given. `World.synchronize` adds, moves and removes them;
   `getLocalState` gives the local player's state; `getSky`/`applySky` read and set the time and
   weather; `getSeed` gives the seed.
4. **The game loop.** `GameController` takes a session at any time (`setMultiplayer`): each loop it
   sends the player's state and applies the newest world; a host sends the sky about once a second,
   a visitor applies it.
5. **The menus.** The M menu's toggle connects, hosts the world (the save's name, its seed and
   sky), shows green once hosted, and leaves when switched off or when the game ends. The
   Multiplayer screen connects when opened, shows the worlds ("fakeworld · 2 players") or the
   unreachable line, and has a **Join** button: joining starts a visitor game (a new world from the
   host's seed, not saved); the world closing, or Escape, returns to the Multiplayer screen.
6. **Class diagram.**

## Not in this change

Player names; saving anything for visitors; collisions between players.
