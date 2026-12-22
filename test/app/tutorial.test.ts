import assert from 'node:assert/strict';
import { test } from 'node:test';
import { tutStart, tutStep, type PromptTrigger } from '../../src/app/tutorial.ts';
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

test('tutorial: a seen prompt never shows again', () => {
  const world = tutorialWorld();
  const triggers: readonly PromptTrigger[] = [{ id: 'tut.move', seconds: 3, when: () => true }];
  assert.equal(tutStep(tutStart([]), world, false, 0, triggers).active, 'tut.move');
  const seen = tutStart(['tut.move', 'some.other.seen.id']);
  assert.equal(tutStep(seen, world, false, 0, triggers), seen);
});

test('tutorial: only one prompt shows at a time', () => {
  const world = tutorialWorld();
  const triggers: readonly PromptTrigger[] = [
    { id: 'tut.red', seconds: 3, when: () => true },
    { id: 'tut.move', seconds: 3, when: () => true },
  ];
  const first = tutStep(tutStart([]), world, false, 0, triggers);
  assert.equal(first.active, 'tut.red');
  assert.equal(tutStep(first, world, false, 0, triggers.slice(1)).active, 'tut.red');
  assert.ok(!first.seen.includes('tut.move'));
});

test('tutorial: a timed prompt leaves after its time', () => {
  const world = tutorialWorld();
  const triggers: readonly PromptTrigger[] = [{ id: 'tut.red', seconds: 3, when: () => true }];
  const start = tutStep(tutStart([]), world, false, 0, triggers);
  const reading = tutStep(start, world, false, 1, triggers);
  assert.equal(reading.age, 1);
  world.status = 'choosing';
  assert.equal(tutStep(reading, world, false, 5, triggers), reading);
  world.status = 'playing';
  assert.equal(tutStep(reading, world, false, 1.99, triggers).active, 'tut.red');
  assert.equal(tutStep(reading, world, false, 2, triggers).active, null);
});
