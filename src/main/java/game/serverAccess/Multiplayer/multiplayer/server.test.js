import { test } from 'node:test';
import assert from 'node:assert/strict';
import WebSocket from 'ws';
import { startServer } from './server.js';

/** A client that collects the server's messages and can wait for one of a type. */
function client(port) {
  const socket = new WebSocket(`ws://localhost:${port}`);
  const received = [];
  const waiting = [];
  socket.on('message', (data) => {
    const message = JSON.parse(data.toString());
    received.push(message);
    for (const wait of [...waiting]) {
      if (wait.matches(message)) {
        waiting.splice(waiting.indexOf(wait), 1);
        wait.resolve(message);
      }
    }
  });
  return {
    socket,
    send: (message) => socket.send(JSON.stringify(message)),
    next(matches) {
      const already = received.find(matches);
      if (already) {
        received.splice(received.indexOf(already), 1);
        return Promise.resolve(already);
      }
      return new Promise((resolve, reject) => {
        waiting.push({ matches, resolve });
        setTimeout(() => reject(new Error('no such message in time')), 2000);
      });
    },
  };
}

const ofType = (type) => (message) => message.type === type;

test('two players meet in a hosted world over a real connection', async () => {
  const server = startServer(0);
  await new Promise((resolve) => server.on('listening', resolve));
  const port = server.address().port;
  const host = client(port);
  const visitor = client(port);
  try {
    const hostId = (await host.next(ofType('welcome'))).playerId;
    const visitorId = (await visitor.next(ofType('welcome'))).playerId;
    assert.notEqual(hostId, visitorId, 'each connection gets its own ID');

    host.send({ type: 'host', name: 'fakeworld', seed: 42, sky: 'noon' });
    const { worldId } = await host.next(ofType('hosted'));

    visitor.send({ type: 'list' });
    const list = await visitor.next(ofType('worlds'));
    assert.deepEqual(list.worlds, [{ id: worldId, name: 'fakeworld', players: 1 }]);

    visitor.send({ type: 'join', worldId });
    const joined = await visitor.next(ofType('joined'));
    assert.equal(joined.seed, 42);

    host.send({ type: 'state', state: 'host-here' });
    visitor.send({ type: 'state', state: 'visitor-here' });
    const seen = await visitor.next(
      (message) => message.type === 'world' && Object.keys(message.players).length === 2
        && message.players[hostId] === 'host-here');
    assert.equal(seen.players[visitorId], 'visitor-here');

    host.socket.close();
    assert.deepEqual(await visitor.next(ofType('closed')), { type: 'closed', worldId });
  } finally {
    host.socket.terminate();
    visitor.socket.terminate();
    server.close();
  }
});
