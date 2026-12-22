import assert from 'node:assert/strict';
import { test } from 'node:test';
import { driftPos, titleWorld } from '../../src/app/title.ts';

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

test('title drift: slow', () => {
  const start = Object.freeze({ x: 700, y: 940 });
  const period = 64;
  const step = 1 / 8;
  assert.deepEqual(driftPos(0, start), start);
  assert.deepEqual(driftPos(period, start), start);
  assert.notDeepEqual(driftPos(period / 4, start), start);
  let before = driftPos(0, start);
  for (let time = step; time <= period; time += step) {
    const after = driftPos(time, start);
    assert.ok(Math.hypot(after.x - start.x, after.y - start.y) <= 300);
    assert.ok(Math.hypot(after.x - before.x, after.y - before.y) <= 20 * step);
    before = after;
  }
});
