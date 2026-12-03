# In-game menu (M), and moving multiplayer off the save screen

## Intent

Get the menus right before the multiplayer code joins the game. Multiplayer leaves the save
screen, and the game gains a small pop-up opened with **M**, the place for settings changed while
playing. For now it holds one: **Activate multiplayer**, with a green/red dot that shows whether
the player is connected to the server, and so could be joined.

Later, and not in this change: a **Multiplayer** button above Start Game opening a list of worlds
to join, with Back and a line for when the server cannot be reached. Joining someone's world will
mean playing in their world (their seed, time and weather), as a visitor whose game is not saved,
sent back to the menu if they leave.

## Goals

- The save screen has no Multiplayer button or multiplayer status line any more.
- In a game, **M** opens the pop-up over the game; **M** or **Escape** closes it. While it is open,
  Escape closes the pop-up instead of leaving the game, and the game keeps running underneath.
- The pop-up's **Activate multiplayer** toggle connects to the server (the address `Main` already
  uses) when switched on and disconnects when switched off. The dot is green while connected and
  red otherwise; a line under it says "Connecting…" or "Could not connect to the server." when
  that applies.
- Leaving the game closes any connection.

## Non-goals

- Sharing anything over the connection: positions, worlds, joining (the multiplayer merge).
- The title screen's Multiplayer button and world list.
- Pausing the game.

## Approaches

1. **Through the game's key handling, as Escape is** (chosen). M joins the key map in
   `PlayerCommand` as a new `MENU` command; `GameController` hands it to the menus through a
   callback, as it hands back the end of the game, and does not pass it to the world. All the
   game's keys stay in one map and use the key-code reading.
2. The game screen listens for M itself. Rejected: keys would be handled in two places, and M
   would sit outside the key map.

## Design

- **`PlayerCommand`**: `OtherCommandType.MENU`, mapped from `"+m"`.
- **`GameController`**: a new constructor taking an `onMenu` callback as well as `onGameExit`; a
  `MENU` command runs `onMenu` on the Swing thread and goes no further. The existing constructors
  pass a callback that does nothing.
- **`InGameMenu`** (new, menu view): the pop-up panel. It has the toggle, the dot and the status
  line, and takes M and Escape to close itself. It holds no connection logic: it reports the toggle
  and is told the connection's state.
- **`PanelManager`**: lays the pop-up over the game panel, shows and hides it, gives the keyboard
  to it while it is open and back to the game after, and owns the connection: the code that
  connected from the save screen moves here, unchanged in what it does, and also closes the
  connection when the game ends.
- **`SaveMenuPanel`**: the Multiplayer button and its status line are removed.
- **Held keys**: opening the pop-up lets go of any movement keys held at that moment, so the
  player does not keep walking while the keyboard is with the pop-up.

## Constraints

- `PlayerCommand` and `GameController` are Michael's; `PanelManager`, `SaveMenuPanel` and `Main`
  are Henry's. The pull request needs a heads-up to both.
- The game is drawn by the renderer onto `GamePanel`; the pop-up is an ordinary Swing panel on top
  of it, so it needs no change to the renderer.

## Left to the builder

- The pop-up's exact look, following the other menus' colours and fonts.
- Tests: the key map and the controller's callback without a display; the pop-up's toggle, dot
  and closing keys without a display where Swing allows; the save screen no longer has the button.
- The class diagram, per the team's policy.

## Added: the title screen's Multiplayer screen (menu only)

Asked for after the first part was built: a **Multiplayer** button above Start Game, opening a
**Multiplayer** screen with the list of worlds to join, a **Back** button to the title screen, and
a line for when the server cannot be reached. Only the menu: nothing connects to the server yet,
so the list always says "No worlds to join yet." and the unreachable line stays hidden until
something calls `showServerUnreachable(true)`. New: `MultiplayerMenuPanel`, `ScreenId.MULTIPLAYER`;
`StartMenuPanel` takes the Multiplayer button's action first.

