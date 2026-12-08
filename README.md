Notes for collaboration methods and class designs:
- [Collaboration and class design notes](https://docs.google.com/document/d/1hk6UIoUFeQurILgY8SrJHeUEdcINJ-Gnw2gLwtYSpO0/edit?tab=t.0)

# Team Project

## Team Information

- Michael Zhou
- Yueheng Guan
- Jimmy Zeng
- Henry Xu

## Project Domain

**Games and entertainment.** We are building a 2D sandbox adventure in Java with a Swing interface.
Players explore a procedurally generated overworld, fight monsters with melee and ranged weapons,
and save their worlds locally to continue playing later. The environment includes different biomes,
terrain elevations, water, trees, a day/night cycle, and weather effects.

Combat includes charged attacks, projectiles, shields, parries, status effects, experience, and
level progression. Players can change their skin and consult an in-game wiki for controls,
weapons, monsters, and status effects. A side-view cave scene is also implemented and can be
accessed through the debug menu.

Players can open their local world to visitors through a multiplayer server, or browse and join
another player's hosted world. Optional live weather reflects a selected city's weather or an
approximate location obtained from the player's internet address.

## User Stories

The four MVP user stories and their owners follow slide 2 of the
[final project presentation](https://docs.google.com/presentation/d/1KR3MEWNLdHsRortCG-sU-OZ8qWlGmd-nV5WxfXHGV6c/edit).
Wording is lightly edited for grammar and punctuation.

| ID | User story | Responsible team member |
| --- | --- | --- |
| US1 — Explore an Immersive World | As a player, I want to explore an endless, immersive world with varied terrain—hills, cliffs, lakes, mountains, and caves—and immersive weather, so every experience is unique. | Jimmy Zeng |
| US2 — Fight Monsters | As a player, I want to be able to move the character and fight monsters and other players with different weapons and a parry shield, so I can enjoy the combat. | Michael Zhou |
| US3 — Manage Worlds & Settings | As a player, I want to browse, load, and manage saved worlds and customize my window size or fullscreen mode, so I can return to my progress and play the way I like. | Henry Xu |
| US4 — Play with Friends | As a player, I want to host a world or join a friend's online, and see each other move, fight, and share the same sky in real time. | Yueheng Guan |

The presentation's Create World walkthrough further specifies US3: “As a player, I want to
start a new world with a name and an optional seed.” Live weather is part of US1.

## Use Cases

### UC1 · Explore the Overworld (US1)

- **Primary entity** — Player
- **Preconditions** — A world is open in the top-down view and gameplay is active.
- **Trigger** — The player gives a movement command.
- **Success outcome** — The character moves through the world and newly reached terrain comes into view.

**Main success scenario**

1. The player uses **W, A, S, D** to move, optionally holding **Shift** to run.
2. The game updates movement and checks terrain and collisions.
3. The camera follows the character and the game renders the surrounding terrain.
4. The player presses **Space** to jump when needed to reach higher ground.

**Extensions**

- **2a.** An obstacle or elevation blocks movement. The player changes direction or jumps where the height permits.
- **2b.** The player enters water. Movement slows until the player leaves it.

### UC2 · Browse and Load a Local World (US3)

- **Primary entity** — World
- **Preconditions** — The start menu is open and a compatible local save exists.
- **Trigger** — The player chooses **Start Game**.
- **Success outcome** — The selected world opens with its saved state restored.

**Main success scenario**

1. The game lists local `.dat` saves by name.
2. The player selects a save and clicks **Load**.
3. The game reads the saved world and restores runtime resources, including textures and terrain rendering.
4. Gameplay begins in the selected world.

**Extensions**

- **1a.** No save exists. The player creates a world using **New World** instead.
- **3a.** Loading fails or the save is incompatible. The game displays a load error and returns to the save menu.

### UC3 · Adjust the Display Settings (US3)

- **Primary entity** — Settings
- **Preconditions** — The start menu is open.
- **Trigger** — The player chooses **Settings**.
- **Success outcome** — The window uses the selected size and fullscreen mode for the current session.

**Main success scenario**

1. The Settings menu displays the current display configuration.
2. The player selects **800 × 600** or **1600 × 900**, and chooses whether to use fullscreen.
3. The player clicks **Apply**.
4. The game applies the display settings.

**Extensions**

- **2a.** The player chooses **Back** without applying. The unapplied selection is discarded.

### UC4 · Create and Save a World (US3)

- **Primary entity** — World
- **Preconditions** — The local world selection menu is open.
- **Trigger** — The player chooses **New World**.
- **Success outcome** — A new playable world is created and stored locally.

**Main success scenario**

1. The player enters a world name and an optional seed. Leaving the seed blank generates a random seed; the seed randomization option is also available.
2. The player requests creation of the world.
3. The game cleans the name, adds a numeric suffix if needed to make it unique, resolves the seed, initializes the world, and writes its initial save.
4. The player explores and plays in the world.
5. The player opens the in-game menu and selects **Save and Quit**.
6. The game saves the world and returns to the local world selection menu.

**Extensions**

- **3a.** The save catalog cannot be read. The game reports that world creation cannot proceed.
- **3b.** The seed is text rather than a whole number. The game converts it to a numeric seed using its hash.
- **3c.** Creation or the initial save fails. The game displays an error instead of starting the session.

### UC5 · Fight Monsters or Other Players (US2)

- **Primary entities** — Player, Entity, Weapon, Bullet
- **Preconditions** — Gameplay is active and a monster or another player is nearby; combat with another player requires a multiplayer session.
- **Trigger** — The player attacks with the equipped weapon.
- **Success outcome** — The attack affects a valid target; defeating it awards experience.

**Main success scenario**

1. The player selects a melee weapon with **E** or a ranged weapon with **Q**.
2. The player aims and presses **J**, or holds and releases **J** for a charged attack.
3. The game checks whether the weapon can be used and starts its attack behavior.
4. A melee hit or projectile interacts with a valid target.
5. The game applies damage, knockback, and any associated status effects.
6. If the target dies, the attacking player receives experience. Gaining a level also grants a potion.

**Extensions**

- **3a.** The weapon is on cooldown or cannot be used in the current state. The attack does not start.
- **4a.** The attack misses. No target takes damage.
- **4b.** The player is attacked and holds **K**. The shield reduces damage; a correctly timed parry blocks the hit and stuns the attacker.
- **5a.** The player dies. The death menu offers **Respawn** or an option to leave the world.

### UC6 · Host or Join a Multiplayer World (US4)

- **Primary entities** — World, Player
- **Preconditions** — The multiplayer server is reachable; the host has a local world open.
- **Trigger** — The host enables **Activate multiplayer** in the in-game menu.
- **Success outcome** — A visitor joins the hosted world and players can see and interact with one another.

**Main success scenario**

1. The host enables multiplayer for the current world.
2. The game connects to the server and registers the world's name, seed, and sky state.
3. Another player chooses **Multiplayer** from the start menu.
4. The visitor selects a listed world and chooses **Join**.
5. The visitor initializes a world using the host's seed and receives synchronized state.
6. Clients exchange player state and interaction commands through the server; the host also supplies monster and sky state.

**Extensions**

- **2a.** The server is unreachable. The game displays a connection failure.
- **4a.** No world is being hosted. There is no world available to join.
- **6a.** The host leaves or disables multiplayer. Visitors return to the multiplayer menu.
- **6b.** A visitor chooses **Leave World**. The visit ends without saving the host's world locally.

### UC7 · Apply Live Weather (US1)

- **Primary entity** — Weather
- **Preconditions** — A world is open, the debug menu is available, and the client has internet access.
- **Trigger** — The player selects a live-weather option in the debug menu.
- **Success outcome** — The game applies weather corresponding to the selected location.

**Main success scenario**

1. The player selects **Live weather: a city...** and enters a city name, or chooses **Live weather: guess from internet**.
2. The game resolves the city or approximate location to coordinates.
3. The game requests the location's current weather code.
4. The game maps the returned code to an in-game weather condition and displays the result.

**Extensions**

- **2a.** The location cannot be resolved. The game displays an error.
- **3a.** The weather request fails. The game reports the failure.
- **4a.** The player selects **Live weather: off** to disable the feature.

## Minimum Viable Product (MVP)

The playable scope covers local world management, exploration, combat, and multiplayer interaction.
The assignments below match the four user story owners in the final presentation.

| Team member | MVP lead assignment |
| --- | --- |
| Jimmy Zeng | US1; UC1 and UC7 — immersive world exploration, terrain, caves, and weather |
| Henry Xu | US3; UC2, UC3, and UC4 — browsing, loading, and managing worlds; window size and fullscreen settings |
| Michael Zhou | US2; UC5 — character movement, combat against monsters and players, weapons, and the parry shield |
| Yueheng Guan | US4; UC6 — hosting and joining worlds, synchronized player interaction, and shared sky state |

## Entities

This table includes domain objects and the central world coordinator. `World` is implemented in
the interactor layer; `GameSettings` is a configuration class rather than a gameplay entity.

| Domain model | Key instance variables | Relevant behavior |
| --- | --- | --- |
| [`World`](src/main/java/game/interactor/World.java) | `seed`, `player`, `sceneList` | `initialize()` creates or restores the world; `tick()` advances gameplay; `applyRequests()` applies queued changes; `getSnapshot()` collects visual and sound output. |
| [`Scene`](src/main/java/game/interactor/gameModel/scene/Scene.java) | Defined by concrete subclasses | Provides `tick(World)`, `applyRequests()`, `getRenderableLayers()`, and `loadTexture()`. |
| [`Entity`](src/main/java/game/interactor/gameModel/entities/Entity.java) | `stats`, `stateManager`, `dead`; physics state inherited from `PhysicsBody` | Updates movement and status, takes damage, jumps, and participates in interactions. |
| [`Player`](src/main/java/game/interactor/gameModel/entities/Player.java) | `skin`, `arsenal`, `wielding`, `shield` | Selects weapons, attacks, uses items, blocks, gains experience, changes skin, and respawns. |
| [`Weapon`](src/main/java/game/interactor/gameModel/items/weapons/Weapon.java) | `sound`, `damage`, `range`, `knockback`, `attackInterval`, `cooldowns` | Defines use, release, attacks, and cooldowns; subclasses implement different melee and ranged attacks. |
| [`Bullet`](src/main/java/game/interactor/gameModel/bullets/Bullet.java) | `owner`, `target`, `velocityX`, `velocityY`, `flown`, `range` | Advances projectiles and provides targeting, collision, impact, and lifetime behavior. |
| [`Inventory`](src/main/java/game/interactor/gameModel/systems/inventorysystem/Inventory.java) | `slots`, an array of `ItemStack` objects | Adds, removes, and packs items in a nine-slot hotbar. Weapons are managed separately by `Arsenal`. |
| [`Texture`](src/main/java/game/interactor/gameModel/Texture.java) | `frames`, `image`, `width`, `height`, `frameIndex`, `tickcount` | Advances animation with `tick()`, returns the current image, and restarts playback with `reset()`. |
| [`Sound`](src/main/java/game/interactor/gameModel/Sound.java) | `files` for each sound enum value | Resolves sound files, including skin-specific player sounds, for playback. |
| [`Chunk`](src/main/java/game/interactor/gameModel/terrain/Chunk.java) | `chunkX`, `chunkY`, `blocks`, `heights` | Stores terrain tiles; `blockAt()` and `heightAt()` query a local tile. |

**APIs in Project:**

1. **Multiplayer — project WebSocket server.** The Java client exchanges JSON messages with a
   Node.js server using the `ws` package. The protocol supports world listing, hosting, joining,
   player state, interaction commands, and host-controlled monster and sky updates. The client
   configures `teach.cs.utoronto.ca:28056` as the server address.
2. **Weather — Open-Meteo.** The client uses
   [geocoding](https://geocoding-api.open-meteo.com/v1/search) to find a city and the
   [forecast endpoint](https://api.open-meteo.com/v1/forecast) to request `current=weather_code`.
   Requests use OkHttp and responses are parsed with `org.json`. Weather data is provided by
   [Open-Meteo](https://open-meteo.com/).
3. **Approximate location — ipwho.is.** The optional
   [IP geolocation endpoint](https://ipwho.is/) supplies coordinates for the live-weather
   location-guessing option. The implementation requires no API key for these weather and location requests.

## Design Diagrams

- [Level 0 — overall architecture](uml/Level0.drawio)
- [Level 1 — inner Clean Architecture](uml/Level1-InnerCA.drawio)
- [Level 2 — World and its collaborators](uml/Level2-World.drawio)
- [Sequence diagram — one controller frame](uml/Controller-One-Frame-Sequence.drawio)
- [Outer architecture source diagram](uml/sourcefile/OuterCA.drawio)

Open the `.drawio` files in diagrams.net or a compatible editor.

## How to Run

### Requirements

- **JDK 26**, matching `maven.compiler.release` in `pom.xml`.
- **Maven**, or an IDE with Maven support.
- A graphical desktop environment for Swing.
- Internet access for dependency downloads, multiplayer, and optional live weather.
- **Node.js and npm** only if running the multiplayer server yourself.

### Start the Game

1. Clone the repository and open it as a Maven project.
2. Configure the SDK as JDK 26 and import the Maven dependencies.
3. Set the working directory to the repository root so resource and save paths resolve correctly.
4. Run `app.Main.main()` in [`Main.java`](src/main/java/app/Main.java).
5. Choose **Start Game** to load a local save or create a world with **New World**.
6. While playing, open the menu with **Esc** or **M** and choose **Save and Quit** to save progress.

Local saves are stored in `src/main/resources/saves/` as `.dat` files.

### Controls

| Control | Action |
| --- | --- |
| **W, A, S, D** | Move; combine two directions for diagonal movement. |
| **Shift** while moving | Run. |
| **Space** | Jump. |
| **E** | Equip the melee weapon; press again with a melee weapon equipped to cycle melee weapons. |
| **Q** | Equip the ranged weapon; press again with a ranged weapon equipped to cycle ranged weapons. |
| Hold **Q** or **E**, then **1–9** | Select a numbered weapon from that category. |
| **J** | Attack with the equipped weapon. |
| Hold and release **J** | Charge and release a weapon that supports charging. |
| **Shift + W/A/S/D** while charging | Switch the locked target for supported ranged weapons. |
| **Z** | Toggle the staff's stored-charge mode when applicable. |
| Hold **K** | Raise the shield; time the initial raise to parry. |
| **1–9** without Q/E | Immediately use the item in the corresponding hotbar slot. |
| **Esc** or **M** | Open or close the in-game menu. |

The in-game **Wiki** explains operations, weapons, monsters, and status effects. The menu also
provides skin selection and debug controls. Opening the menu pauses single-player gameplay;
an active multiplayer session continues running.

### Multiplayer

1. Ensure the configured multiplayer server is running and reachable.
2. As host, open a local world and enable **Activate multiplayer** in the in-game menu.
3. As visitor, choose **Multiplayer** from the start menu, select a hosted world, and choose **Join**.
4. Visitors use **Leave World** to leave. The hosted session closes when the host leaves or stops hosting.

To run the included server yourself:

```sh
cd src/main/java/game/serverAccess/Multiplayer/multiplayer
npm install
node server.js 28056
```

For another server location, update `MULTIPLAYER_HOST` and `MULTIPLAYER_PORT` in
`src/main/java/app/Main.java` before launching the client. Starting a local server alone does
not redirect the client from its configured remote host.

### Build and Tests

From the repository root:

```sh
mvn compile
mvn test
mvn checkstyle:check
```

For the server tests, run `npm test` from the multiplayer server directory after installing dependencies.
Some Java tests exercise Swing windows and require a graphical environment.

## Notes

- This README describes remote `main`, reviewed at commit `f83243d85a80764e7f02edb9c492aacfc6ba1d66`.
- New worlds are generated from seeds; launching the application no longer creates a sample world in `main`.
- Saves use Java serialization. Older saves may be incompatible after model changes.
- Visitors initialize their world from the host's seed and synchronized gameplay state; they do not download a copy of the host's save file.
- Side-view caves can be demonstrated through **Enter nearest cave** / **Leave cave** in the debug menu.
- **Screenshots and animations:** current gameplay captures still need to be added. Suggested captures are exploration, combat, world selection, and multiplayer.
