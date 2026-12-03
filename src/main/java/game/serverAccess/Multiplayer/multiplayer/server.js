import { pathToFileURL } from 'node:url';
import { WebSocketServer } from 'ws';
import { Worlds } from './worlds.js';

/** How often each world's players hear everyone's state: once per game loop, 60 times a second. */
export const GAME_LOOP_MS = 1000 / 60;

/**
 * Starts the multiplayer server: each connection gets an ID of its own, its messages go to the
 * worlds (worlds.js), and what they answer is sent back out. Every game loop, each world's players
 * hear everyone's state in it.
 *
 * @param {number} port the port to listen on; 0 picks a free one
 * @returns {WebSocketServer} the server; closing it stops the game loop too
 */
export function startServer(port) {
  const server = new WebSocketServer({ port });
  const worlds = new Worlds();
  const sockets = new Map();
  let nextPlayer = 1;

  function send(outgoing) {
    for (const { to, message } of outgoing) {
      const socket = sockets.get(to);
      if (socket && socket.readyState === 1) {
        socket.send(JSON.stringify(message));
      }
    }
  }

  server.on('connection', (socket) => {
    const playerId = `p${nextPlayer++}`;
    sockets.set(playerId, socket);
    socket.on('error', console.error);
    socket.on('message', (data) => send(worlds.receive(playerId, data.toString())));
    socket.on('close', () => {
      sockets.delete(playerId);
      send(worlds.disconnect(playerId));
    });
    send(worlds.connect(playerId));
  });

  const gameLoop = setInterval(() => send(worlds.tick()), GAME_LOOP_MS);
  server.on('close', () => clearInterval(gameLoop));
  return server;
}

// Run directly, as `node server.js [port]`, it starts listening.
if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
  const port = Number(process.argv[2] ?? 8080);
  const server = startServer(port);
  server.on('listening', () => console.log(`Multiplayer server listening on port ${port}`));
}
