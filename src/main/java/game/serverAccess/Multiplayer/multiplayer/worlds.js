/**
 * The multiplayer worlds, and who is in each: plain logic, with no network.
 *
 * Every method takes what happened (a player connected, sent a message, disconnected, or a game
 * loop passed) and returns what to send, as a list of { to: playerId, message }. server.js does
 * the sending. A player's state and a world's sky are passed along untouched, so this does not
 * depend on the game's format for them.
 *
 * Messages from players, each with a `type`:
 *   host {name, seed, sky}   offer a world, as its host and first player
 *   list                     the worlds, now and whenever they change
 *   join {worldId}           join a world as a visitor
 *   state {state}            my state, in the world I am in
 *   sky {sky}                the world's time and weather; host only
 *   leave                    leave my world; a host leaving closes it
 */
export class Worlds {
  constructor() {
    /** worldId -> { id, name, seed, sky, host, players: Map<playerId, state> } */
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
      case 'sky':
        return this.setSky(playerId, message.sky);
      case 'leave':
        return this.leave(playerId);
      default:
        return error(playerId, `Unknown message type: ${message.type}`);
    }
  }

  /** A game loop passed: each world's players hear everyone's state in it. */
  tick() {
    const out = [];
    for (const world of this.worlds.values()) {
      const message = { type: 'world', players: Object.fromEntries(world.players), sky: world.sky };
      for (const playerId of world.players.keys()) {
        out.push({ to: playerId, message });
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
      host: playerId,
      players: new Map([[playerId, null]]),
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
    world.players.set(playerId, null);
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
    world.players.set(playerId, state);
    return [];
  }

  setSky(playerId, sky) {
    const world = this.worldOf(playerId);
    if (!world || world.host !== playerId) {
      return error(playerId, 'Only the host sets the sky.');
    }
    world.sky = sky;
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

/** Drops list updates already in a batch, which a newer one is about to replace. */
function withoutListUpdates(out) {
  return out.filter((each) => each.message.type !== 'worlds');
}

function error(playerId, reason) {
  return [{ to: playerId, message: { type: 'error', reason } }];
}
