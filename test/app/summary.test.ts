import assert from 'node:assert/strict';
import test from 'node:test';
import { recordResult } from '../../src/app/progress.ts';
import { newSave } from '../../src/app/save.ts';
import { summarize } from '../../src/app/summary.ts';
import { DT } from '../../src/core/data/arsenal.ts';
import { ENDLESS, loadoutFor, missionById } from '../../src/core/data/missions.ts';
import { createWorld, stars } from '../../src/core/sim.ts';
import type { World } from '../../src/core/types.ts';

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
  assert.deepEqual(summary.records, { seconds: 'improved', kills: 'improved', stars: 'improved' });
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

function checkStars(world: World, expected: boolean[]) {
  const save = newSave();
  if (world.m.id > 1) save.stars[world.m.id - 1] = 1;
  const summary = summarize(save, world);
  assert.equal(summary.kind, 'mission');
  assert.deepEqual(summary.criteria.map(c => c.earned), expected);
  assert.equal(summary.criteria.filter(c => c.earned).length, stars(world));
  assert.equal(summary.stars, stars(world));
  return summary;
}

test('fixed-clock stars include the exact kill and damage thresholds', () => {
  const world = finished();
  const { kills, hpLoss } = world.m.par;
  world.stats.kills = kills;
  world.stats.damageTaken = hpLoss;
  const { criteria } = checkStars(world, [true, true, true]);
  assert.deepEqual(criteria[1], { kind: 'kills', kills, earned: true });
  assert.deepEqual(criteria[2], { kind: 'damage', maxDamage: hpLoss, earned: true });
  world.stats.kills--;
  checkStars(world, [true, false, true]);
  world.stats.damageTaken += 0.01;
  checkStars(world, [true, false, false]);
});

test('one tick beyond par loses the time bonus even when saved seconds match', () => {
  const world = finished(2);
  const { seconds } = world.m.par;
  world.tick = Math.round(seconds / DT);
  const onTime = checkStars(world, [true, true, true]);
  assert.deepEqual(onTime.criteria[1], { kind: 'time', seconds, earned: true });
  world.tick++;
  const late = checkStars(world, [true, false, true]);
  assert.equal(onTime.seconds, late.seconds);
  assert.equal(onTime.elapsed, seconds);
  assert.equal(late.elapsed, world.tick * DT);
  assert.ok(late.elapsed > seconds);
});

test('defeat and Endless never award campaign stars', () => {
  checkStars(finished(2, 'lost'), [false, false, false]);
  const save = newSave();
  save.stars[10] = 1;
  const summary = summarize(save, finished(ENDLESS.id));
  assert.equal(summary.criteria, null);
  assert.equal(summary.stars, 0);
});

test('first results become ties on replay and slower runs keep the previous bests', () => {
  const save = newSave();
  const world = finished();
  const first = summarize(save, world);
  assert.equal(first.kind, 'mission');
  assert.deepEqual(first.before, { seconds: null, kills: null, stars: 0 });
  assert.deepEqual(first.records, { seconds: 'first', kills: 'first', stars: 'first' });
  recordResult(save, first);
  const tie = summarize(save, world);
  assert.equal(tie.kind, 'mission');
  assert.deepEqual(tie.records, { seconds: null, kills: null, stars: null });
  world.tick *= 2;
  world.stats.kills--;
  world.stats.damageTaken = world.m.par.hpLoss + 1;
  const slower = summarize(save, world);
  assert.equal(slower.kind, 'mission');
  assert.deepEqual(slower.after, first.after);
  assert.deepEqual(slower.records, tie.records);
});

test('a defeat records kills, including zero, without inventing a completion time', () => {
  const save = newSave();
  const world = finished(1, 'lost');
  world.stats.byKind.sipahi = world.stats.kills = 0;
  const loss = summarize(save, world);
  assert.equal(loss.kind, 'mission');
  assert.deepEqual(loss.after, { seconds: null, kills: 0, stars: 0 });
  assert.deepEqual(loss.records, { seconds: null, kills: 'first', stars: null });
  recordResult(save, loss);
  const win = summarize(save, finished());
  assert.equal(win.kind, 'mission');
  assert.deepEqual(win.before, loss.after);
  assert.deepEqual(win.records, { seconds: 'first', kills: 'improved', stars: 'first' });
});

test('legacy stars survive the first measured run', () => {
  const save = newSave();
  save.stars[1] = 3;
  const summary = summarize(save, finished());
  assert.equal(summary.kind, 'mission');
  assert.deepEqual(summary.before, { seconds: null, kills: null, stars: 3 });
  assert.deepEqual(summary.records, { seconds: 'first', kills: 'first', stars: null });
  assert.equal(summary.after.stars, 3);
});

test('Endless compares whole seconds with the previous best before settlement', () => {
  const save = newSave();
  save.stars[10] = 1;
  const world = finished(ENDLESS.id, 'lost');
  for (const [before, after, delta, record] of [
    [0, 90, 90, 'first'],
    [70, 90, 20, 'improved'],
    [90, 90, 0, null],
    [105, 105, -15, null],
  ] as const) {
    save.endlessBest = before;
    const summary = summarize(save, world);
    assert.equal(summary.kind, 'endless');
    assert.equal(save.endlessBest, before);
    recordResult(save, summary);
    assert.equal(summary.before, before);
    assert.equal(summary.after, after);
    assert.equal(summary.delta, delta);
    assert.equal(summary.record, record);
    assert.equal(save.endlessBest, after);
    assert.deepEqual(save.best, {});
    assert.deepEqual(save.stars, { 10: 1 });
  }
});
