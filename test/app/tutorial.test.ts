import assert from 'node:assert/strict';
import { test } from 'node:test';
import { tutStart, tutStep } from '../../src/app/tutorial.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { createWorld } from '../../src/core/sim.ts';

function tutorialWorld(mission = 1) {
  return createWorld(missionById(mission), 42, expectedLoadout(mission));
}

test('tutorial: nothing shows when no trigger is true', () => {
  const world = tutorialWorld(2);
  const start = tutStart([]);
  const next = tutStep(start, world, false, 0);
  assert.deepEqual(next, { active: null, age: 0, seen: [] });
});
