import assert from 'node:assert/strict';
import { test } from 'node:test';
import { titleWorld } from '../../src/app/title.ts';

test('title scene: no enemies', () => {
  const world = titleWorld();
  assert.equal(world.m.id, 1);
  assert.equal(world.tick, 0);
  assert.deepEqual(world.p.pos, world.m.start);
  assert.deepEqual(world.loadout, { weapons: ['insas'], passives: [], saathi: [] });
  assert.ok(world.m.obstacles.length > 0);
  assert.deepEqual(world.enemies, []);
  assert.deepEqual(world.shots, []);
  assert.deepEqual(world.blasts, []);
});
