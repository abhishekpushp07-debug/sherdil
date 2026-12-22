import assert from 'node:assert/strict';
import test from 'node:test';
import { shouldOffer } from '../../src/app/revive.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { createWorld } from '../../src/core/sim.ts';

function fallen() {
  const world = createWorld(missionById(1), 42, expectedLoadout(1));
  world.status = 'lost';
  world.p.hp = 0;
  return world;
}

test('revive offer: only on first death with an ad ready', () => {
  const world = fallen();
  assert.equal(shouldOffer(world, true), true);
  assert.equal(shouldOffer(world, false), false);
  assert.equal(shouldOffer({ ...world, status: 'playing' }, true), false);
  assert.equal(shouldOffer({ ...world, p: { ...world.p, hp: 1 } }, true), false);
  assert.equal(shouldOffer({ ...world, revived: true }, true), false);
});
