/**
 * The multiplayer worlds, and who is in each: plain logic, with no network.
 *
 * Every method takes what happened (a player connected, sent a message, disconnected, or a game
 * loop passed) and returns what to send, as a list of { to: playerId, message }. server.js does
 * the sending. States, commands and skies are passed along untouched, so this does not depend on
 * the game's format for them.
 *
 * Messages from players, each with a `type`:
 *   host {name, seed, sky}   offer a world, as its host and first player; the seed is text, since
 *                            a 64-bit one does not fit in a JavaScript number
 *   list                     the worlds, now and whenever they change
 *   join {worldId}           join a world as a visitor
 *   state {state}            my state, in the world I am in
 *   command {command}        tell everyone in my world, me included, exactly once
 *   sky {sky}                the world's time and weather; host only
 *   mobs {mobs}              the state of the world's mobs, by ID; host only
 *   leave                    leave my world; a host leaving closes it
 */
export class Worlds {
  constructor() {
    /**
     * worldId -> { id, name, seed, sky, mobs, host, players: Map<playerId, { state, commands }> },
     * where commands are the ones that player has not been told yet.
     */
    this.worlds = new Map();
    /** playerId -> worldId, for players in a world. */
    this.playerWorld = new Map();
    /** Players who asked for the list, and hear when it changes. */
    this.listeners = new Set();
    this.nextWorld = 1;
  }

  /** A player connected: welcome them with their ID. */
  connect(playerId) {
    return [{ to: playerId, message: { type: 'welcome', playerId } }];
  }

  /** A player disconnected: as if they left, and they stop hearing the list. */
  disconnect(playerId) {
    this.listeners.delete(playerId);
    return this.leave(playerId);
  }

  /** A message from a player, as received: a JSON string or an object already read. */
  receive(playerId, raw) {
    let message = raw;
    if (typeof raw === 'string') {
      try {
        message = JSON.parse(raw);
      } catch {
        return error(playerId, 'That message is not JSON.');
      }
    }
    if (message === null || typeof message !== 'object') {
      return error(playerId, 'That message is not JSON.');
    }
    switch (message.type) {
      case 'host':
        return this.host(playerId, message);
      case 'list':
        this.listeners.add(playerId);
        return [{ to: playerId, message: this.listMessage() }];
      case 'join':
        return this.join(playerId, message.worldId);
      case 'state':
        return this.setState(playerId, message.state);
      case 'command':
        return this.addCommand(playerId, message.command);
      case 'sky':
        return this.setByHost(playerId, 'sky', message.sky);
      case 'mobs':
        return this.setByHost(playerId, 'mobs', message.mobs);
      case 'leave':
        return this.leave(playerId);
      default:
        return error(playerId, `Unknown message type: ${message.type}`);
    }
  }

  /**
   * A game loop passed: each world's players hear everyone's state, and their new commands.
   * The host's mobs are for its visitors: the host itself knows better.
   */
  tick() {
    const out = [];
    for (const world of this.worlds.values()) {
      const players = Object.fromEntries(
        [...world.players].map(([playerId, { state }]) => [playerId, state]));
      for (const [playerId, player] of world.players) {
        const commands = player.commands.splice(0);
        const mobs = playerId === world.host ? {} : world.mobs;
        out.push({
          to: playerId,
          message: { type: 'world', players, mobs, sky: world.sky, commands },
        });
      }
    }
    return out;
  }

  host(playerId, { name, seed, sky }) {
    const out = this.leave(playerId);
    const id = `w${this.nextWorld++}`;
    this.worlds.set(id, {
      id,
      name: String(name ?? 'Unnamed world'),
      seed,
      sky: sky ?? null,
      mobs: {},
      host: playerId,
      players: new Map([[playerId, newPlayer()]]),
    });
    this.playerWorld.set(playerId, id);
    out.push({ to: playerId, message: { type: 'hosted', worldId: id } });
    return withoutListUpdates(out).concat(this.listUpdates());
  }

  join(playerId, worldId) {
    const world = this.worlds.get(worldId);
    if (!world) {
      return error(playerId, 'That world is not there any more.');
    }
    const out = this.leave(playerId);
    world.players.set(playerId, newPlayer());
    this.playerWorld.set(playerId, worldId);
    out.push({
      to: playerId,
      message: { type: 'joined', worldId, name: world.name, seed: world.seed, sky: world.sky },
    });
    return withoutListUpdates(out).concat(this.listUpdates());
  }

  setState(playerId, state) {
    const world = this.worldOf(playerId);
    if (!world) {
      return error(playerId, 'You are not in a world.');
    }
    world.players.get(playerId).state = state;
    return [];
  }

  /** Queues a command for everyone in the player's world. */
  addCommand(playerId, command) {
    const world = this.worldOf(playerId);
    if (!world) {
      return error(playerId, 'You are not in a world.');
    }
    for (const player of world.players.values()) {
      player.commands.push(command);
    }
    return [];
  }

  /** Sets what only the host decides about a world: its sky or its mobs. */
  setByHost(playerId, what, value) {
    const world = this.worldOf(playerId);
    if (!world || world.host !== playerId) {
      return error(playerId, `Only the host sets the ${what}.`);
    }
    world[what] = value;
    return [];
  }

  /** Takes a player out of their world; a host leaving closes it for everyone in it. */
  leave(playerId) {
    const world = this.worldOf(playerId);
    if (!world) {
      return [];
    }
    const out = [];
    if (world.host === playerId) {
      for (const other of world.players.keys()) {
        this.playerWorld.delete(other);
        if (other !== playerId) {
          out.push({ to: other, message: { type: 'closed', worldId: world.id } });
        }
      }
      this.worlds.delete(world.id);
    } else {
      world.players.delete(playerId);
      this.playerWorld.delete(playerId);
    }
    return out.concat(this.listUpdates());
  }

  worldOf(playerId) {
    const worldId = this.playerWorld.get(playerId);
    return worldId === undefined ? undefined : this.worlds.get(worldId);
  }

  listMessage() {
    const worlds = [...this.worlds.values()].map((world) => ({
      id: world.id,
      name: world.name,
      players: world.players.size,
    }));
    return { type: 'worlds', worlds };
  }

  listUpdates() {
    const message = this.listMessage();
    return [...this.listeners].map((playerId) => ({ to: playerId, message }));
  }
}

/** A player who just came into a world, and has not said or been told anything there. */
function newPlayer() {
  return { state: null, commands: [] };
}

/** Drops list updates already in a batch, which a newer one is about to replace. */
function withoutListUpdates(out) {
  return out.filter((each) => each.message.type !== 'worlds');
}

function error(playerId, reason) {
  return [{ to: playerId, message: { type: 'error', reason } }];
}
