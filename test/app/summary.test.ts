import assert from 'node:assert/strict';
import test from 'node:test';
import { recordResult } from '../../src/app/progress.ts';
import { newSave } from '../../src/app/save.ts';
import { summarize } from '../../src/app/summary.ts';
import { DT } from '../../src/core/data/arsenal.ts';
import { loadoutFor, missionById } from '../../src/core/data/missions.ts';
import { createWorld } from '../../src/core/sim.ts';

function finished(id = 1, status: 'won' | 'lost' = 'won') {
  const world = createWorld(missionById(id), 1, loadoutFor([], 0));
  world.status = status;
  world.tick = Math.round(90 / DT) + 1;
  world.stats.byKind.sipahi = world.stats.kills = 12;
  world.stats.damageTaken = 5.25;
  world.p.level = 4;
  return world;
}

test('capturing and revisiting a result never settles a second run', () => {
  const save = newSave();
  save.best[1] = { seconds: 110, kills: 10 };
  save.stars[1] = 1;
  const world = finished();
  const original = structuredClone(save);
  const summary = summarize(save, world);
  assert.deepEqual(summarize(save, world), summary);
  assert.deepEqual(save, original);
  assert.equal(summary.kind, 'mission');
  assert.deepEqual(summary.before, { seconds: 110, kills: 10, stars: 1 });
  assert.deepEqual(summary.after, { seconds: 90, kills: 12, stars: 2 });
  assert.equal(summary.damageTaken, 5.25);
  assert.equal(summary.level, 4);

  const snapshot = structuredClone(summary);
  world.stats.byKind.sipahi = 0;
  recordResult(save, summary);
  assert.deepEqual(save.best[1], { seconds: 90, kills: 12 });
  assert.equal(save.stars[1], 2);
  assert.deepEqual(summary, snapshot);
  assert.equal(save.totals.runs, 1);
  assert.equal(save.totals.wins, 1);
  assert.equal(save.totals.seconds, 90);
  assert.equal(save.totals.byKind.sipahi, 12);
});

test('an active world cannot be recorded as a loss', () => {
  const world = finished();
  world.status = 'playing';
  assert.throws(() => summarize(newSave(), world), /active/);
});
