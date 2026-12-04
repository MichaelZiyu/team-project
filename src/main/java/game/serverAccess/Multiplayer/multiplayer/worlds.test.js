import { test } from 'node:test';
import assert from 'node:assert/strict';
import { Worlds } from './worlds.js';

/** The messages sent to one player, in order. */
function to(outgoing, playerId) {
  return outgoing.filter((out) => out.to === playerId).map((out) => out.message);
}

function setUp() {
  const worlds = new Worlds();
  worlds.connect('p1');
  worlds.connect('p2');
  worlds.connect('p3');
  return worlds;
}

test('each connection is welcomed with an ID of its own', () => {
  const worlds = new Worlds();
  assert.deepEqual(worlds.connect('p1'), [{ to: 'p1', message: { type: 'welcome', playerId: 'p1' } }]);
});

test('a hosted world shows in the list as its name and player count', () => {
  const worlds = setUp();
  const hosted = worlds.receive('p1', { type: 'host', name: 'fakeworld', seed: 42, sky: 'noon' });
  const worldId = to(hosted, 'p1')[0].worldId;
  assert.equal(to(hosted, 'p1')[0].type, 'hosted');

  const listed = worlds.receive('p2', { type: 'list' });
  assert.deepEqual(to(listed, 'p2'), [{ type: 'worlds', worlds: [{ id: worldId, name: 'fakeworld', players: 1 }] }]);
});

test('whoever asked for the list hears when it changes', () => {
  const worlds = setUp();
  worlds.receive('p2', { type: 'list' });
  const hosted = worlds.receive('p1', { type: 'host', name: 'fakeworld', seed: 42, sky: null });
  assert.equal(to(hosted, 'p2')[0].type, 'worlds');
  assert.equal(to(hosted, 'p2')[0].worlds.length, 1);
  assert.deepEqual(to(hosted, 'p3'), [], 'p3 never asked');
});

test('joining gives the world its seed and sky, and the count goes up', () => {
  const worlds = setUp();
  const worldId = to(worlds.receive('p1', { type: 'host', name: 'fakeworld', seed: 42, sky: 'dusk' }), 'p1')[0].worldId;
  worlds.receive('p3', { type: 'list' });

  const joined = worlds.receive('p2', { type: 'join', worldId });

  assert.deepEqual(to(joined, 'p2'), [{ type: 'joined', worldId, name: 'fakeworld', seed: 42, sky: 'dusk' }]);
  assert.equal(to(joined, 'p3')[0].worlds[0].players, 2);
});

test('a 64-bit seed sent as text reaches visitors exactly', () => {
  const worlds = setUp();
  const seed = '-4962768465676381896';
  const worldId = to(worlds.receive('p1', JSON.stringify({ type: 'host', name: 'a', seed, sky: null })), 'p1')[0].worldId;
  assert.equal(to(worlds.receive('p2', { type: 'join', worldId }), 'p2')[0].seed, seed);
});

test('each world hears only its own players, every tick', () => {
  const worlds = setUp();
  const a = to(worlds.receive('p1', { type: 'host', name: 'a', seed: 1, sky: 's1' }), 'p1')[0].worldId;
  worlds.receive('p2', { type: 'join', worldId: a });
  worlds.receive('p3', { type: 'host', name: 'b', seed: 2, sky: 's2' });
  worlds.receive('p1', { type: 'state', state: '1.0-2.0,moveleft' });
  worlds.receive('p2', { type: 'state', state: '3.0-4.0,rest' });
  worlds.receive('p3', { type: 'state', state: '9.0-9.0,rest' });

  const ticked = worlds.tick();

  const inA = { type: 'world', players: { p1: '1.0-2.0,moveleft', p2: '3.0-4.0,rest' }, sky: 's1', mobs: {}, commands: [] };
  assert.deepEqual(to(ticked, 'p1'), [inA]);
  assert.deepEqual(to(ticked, 'p2'), [inA]);
  assert.deepEqual(to(ticked, 'p3'), [{ type: 'world', players: { p3: '9.0-9.0,rest' }, sky: 's2', mobs: {}, commands: [] }]);
});

test('a command is told once to everyone in the world, its sender included', () => {
  const worlds = setUp();
  const worldId = to(worlds.receive('p1', { type: 'host', name: 'a', seed: 1, sky: null }), 'p1')[0].worldId;
  worlds.receive('p2', { type: 'join', worldId });
  worlds.receive('p3', { type: 'host', name: 'b', seed: 2, sky: null });

  worlds.receive('p1', { type: 'command', command: 'first' });
  worlds.receive('p2', { type: 'command', command: 'second' });

  const ticked = worlds.tick();
  assert.deepEqual(to(ticked, 'p1')[0].commands, ['first', 'second']);
  assert.deepEqual(to(ticked, 'p2')[0].commands, ['first', 'second']);
  assert.deepEqual(to(ticked, 'p3')[0].commands, [], 'another world');
  assert.deepEqual(to(worlds.tick(), 'p1')[0].commands, [], 'already told');
});

test('only the host sets the sky', () => {
  const worlds = setUp();
  const worldId = to(worlds.receive('p1', { type: 'host', name: 'a', seed: 1, sky: 'noon' }), 'p1')[0].worldId;
  worlds.receive('p2', { type: 'join', worldId });

  assert.equal(to(worlds.receive('p2', { type: 'sky', sky: 'night' }), 'p2')[0].type, 'error');
  worlds.receive('p1', { type: 'sky', sky: 'storm' });

  assert.equal(to(worlds.tick(), 'p2')[0].sky, 'storm');
});

test('the host decides about the mobs, and its visitors hear of them', () => {
  const worlds = setUp();
  const worldId = to(worlds.receive('p1', { type: 'host', name: 'a', seed: 1, sky: null }), 'p1')[0].worldId;
  worlds.receive('p2', { type: 'join', worldId });

  assert.equal(to(worlds.receive('p2', { type: 'mobs', mobs: { mine: 'x' } }), 'p2')[0].type, 'error');
  worlds.receive('p1', { type: 'mobs', mobs: { zombie: 'here' } });

  const ticked = worlds.tick();
  assert.deepEqual(to(ticked, 'p2')[0].mobs, { zombie: 'here' });
  assert.deepEqual(to(ticked, 'p1')[0].mobs, {}, 'the host knows better');
});

test('a visitor leaving is dropped from the world and the count', () => {
  const worlds = setUp();
  const worldId = to(worlds.receive('p1', { type: 'host', name: 'a', seed: 1, sky: null }), 'p1')[0].worldId;
  worlds.receive('p2', { type: 'join', worldId });
  worlds.receive('p2', { type: 'state', state: 'x' });

  worlds.receive('p2', { type: 'leave' });

  assert.deepEqual(Object.keys(to(worlds.tick(), 'p1')[0].players), ['p1'], 'only the host is left');
  assert.equal(to(worlds.receive('p3', { type: 'list' }), 'p3')[0].worlds[0].players, 1);
});

test('the host leaving or disconnecting closes the world for everyone in it', () => {
  for (const goes of ['leave', 'disconnect']) {
    const worlds = setUp();
    const worldId = to(worlds.receive('p1', { type: 'host', name: 'a', seed: 1, sky: null }), 'p1')[0].worldId;
    worlds.receive('p2', { type: 'join', worldId });
    worlds.receive('p3', { type: 'list' });

    const out = goes === 'leave' ? worlds.receive('p1', { type: 'leave' }) : worlds.disconnect('p1');

    assert.deepEqual(to(out, 'p2'), [{ type: 'closed', worldId }], goes);
    assert.deepEqual(to(out, 'p3')[0].worlds, [], goes);
    assert.deepEqual(to(worlds.tick(), 'p2'), [], `${goes}: p2 is in no world now`);
  }
});

test('mistakes are answered with an error, not a crash', () => {
  const worlds = setUp();
  assert.equal(to(worlds.receive('p1', { type: 'join', worldId: 'nope' }), 'p1')[0].type, 'error');
  assert.equal(to(worlds.receive('p1', { type: 'state', state: 'x' }), 'p1')[0].type, 'error');
  assert.equal(to(worlds.receive('p1', { type: 'teleport' }), 'p1')[0].type, 'error');
  assert.equal(to(worlds.receive('p1', 'not json'), 'p1')[0].type, 'error');
});

test('joining another world, or hosting, first leaves the one you are in', () => {
  const worlds = setUp();
  const a = to(worlds.receive('p1', { type: 'host', name: 'a', seed: 1, sky: null }), 'p1')[0].worldId;
  const b = to(worlds.receive('p3', { type: 'host', name: 'b', seed: 2, sky: null }), 'p3')[0].worldId;
  worlds.receive('p2', { type: 'join', worldId: a });

  worlds.receive('p2', { type: 'join', worldId: b });

  const counts = Object.fromEntries(
    to(worlds.receive('p2', { type: 'list' }), 'p2')[0].worlds.map((w) => [w.id, w.players]));
  assert.deepEqual(counts, { [a]: 1, [b]: 2 });
});
