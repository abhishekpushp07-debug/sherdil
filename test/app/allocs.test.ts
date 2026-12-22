import assert from 'node:assert/strict';
import { test } from 'node:test';
import type { World } from '../../src/core/types.ts';
import { countNew } from '../../tools/allocs.ts';

test('allocs: a new shot is counted', () => {
  const world: Pick<World, 'enemies' | 'shots' | 'blasts' | 'pickups' | 'events'> = {
    enemies: [], shots: [], blasts: [], pickups: [], events: [],
  };
  const sample = countNew();
  assert.equal(sample(world), 5); // Initial arrays.
  assert.equal(sample(world), 0);
  const pos = { x: 2, y: 3 }, vel = { x: 0, y: 5 };
  world.shots.push({ side: 'us', pos, vel, damage: 1, pierce: 0, life: 1, r: 2, hit: [] });
  assert.equal(sample(world), 4); // Shot, two vectors and the hit list.
  assert.equal(countNew()(world), 9); // A separate run starts with no known identities.
  pos.y++;
  world.shots[0]!.hit.push(1);
  assert.equal(sample(world), 0);
  world.shots = world.shots.filter(() => true);
  assert.equal(sample(world), 1);

  world.enemies.push({
    id: 1, kind: 'sipahi', pos, hp: 1, maxHp: 1, face: 0, cd: 0, aimT: 0, aimAt: null,
    touchCd: 0, slow: 0, target: false, fixed: false, summonCd: 0, shellCd: 0,
  });
  world.blasts.push({ side: 'them', pos: { ...pos }, r: 3, damage: 2, fuse: 1, total: 1, tag: 'shell' });
  world.pickups.push({ kind: 'josh', pos, value: 1 });
  world.events.push({ type: 'kill', pos, kind: 'sipahi' }, { type: 'rail', a: pos, b: vel, side: 'us' });
  assert.equal(sample(world), 6); // Five records and one new vector, despite multiple aliases.
  world.enemies[0]!.aimAt = { ...pos };
  world.shots[0]!.hit = [];
  world.events = [{ type: 'rail', a: { ...pos }, b: { ...vel }, side: 'us' }];
  assert.equal(sample(world), 6); // Aim, hit list, event list, rail and two endpoints.
  assert.equal(sample(world), 0);
});
