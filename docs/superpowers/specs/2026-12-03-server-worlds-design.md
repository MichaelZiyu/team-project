# Multiplayer server: many worlds

## Intent

Let the multiplayer server hold many worlds at once. A player who switches on **Activate
multiplayer** offers their world; it shows in other players' **Multiplayer** list as its save's name
and how many players are in it ("fakeworld · 2 players"); someone who joins plays in that world as a
visitor (same seed, time and weather) and is sent back to the menu when the host leaves.

This change is the server only. The game keeps pointing at its current address and speaking the old
messages until the game side is built.

## Goals

- Each connection gets an ID of its own from the server, so two players who load the same save do
  not overwrite each other.
- A host offers a world; anyone can ask for the list and is told whenever it changes; a player joins
  a world, sends their state, and receives everyone else's in that world, 60 times a second, as the
  game loop runs; leaving, or the host leaving or disconnecting, is handled cleanly.
- A player's state is passed along untouched, so the server does not depend on the game's format
  (Michael's `WorldState` is still settling).
- The port is chosen when the server starts (default 8080), so a free one can be picked on a shared
  machine such as `teach`.

## Non-goals

- The game side: offering a world from the in-game menu, filling the Multiplayer list, joining.
- Player names, passwords, or saving anything on the server.

## Messages (JSON, each with a `type`)

From a client:
- `host` `{name, seed, sky}`: offer a world; the sender becomes its host and first player.
- `list`: send me the worlds, now and whenever they change.
- `join` `{worldId}`: join a world as a visitor.
- `state` `{state}`: my state, any string, in the world I am in.
- `sky` `{sky}`: from the host only, the world's time and weather, passed on untouched.
- `leave`: leave my world; if I host it, it closes.

From the server:
- `welcome` `{playerId}`: on connecting.
- `hosted` `{worldId}`, `joined` `{worldId, name, seed, sky}`.
- `worlds` `{worlds: [{id, name, players}]}`.
- `world` `{players: {playerId: state}, sky}`: to each world's players, every game loop.
- `closed` `{worldId}`: the world you were in has closed.
- `error` `{reason}`: for a message that cannot be done (no such world, not a host, bad JSON).

## Design

- `worlds.js`: the worlds and who is in them, as plain logic with no network: each incoming
  message in, the messages to send out. Tested with Node's own test runner (`npm test`).
- `server.js`: the WebSocket wiring: gives each connection an ID, hands its messages to `worlds.js`,
  sends what comes back, tells it about disconnections, and sends each world's state every
  `1000 / 60` ms. The port is its first command-line argument.
- `node_modules/` is kept out of git.

## Constraints

- `server.js` is Yueheng's; the pull request needs a heads-up to him, and to Henry, whose button
  points at the old server.
- Runs on Node 20 (`teach`) as well as newer versions.
