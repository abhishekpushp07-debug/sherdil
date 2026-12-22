import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import { test } from 'node:test';
import { DT } from '../../src/core/data/arsenal.ts';
import { ENDLESS, expectedLoadout } from '../../src/core/data/missions.ts';
import { createWorld, step } from '../../src/core/sim.ts';
import { benchRun, BUDGET_MS, verdict, exitFor, mean, parseArgs, percentile, refillHealth, topUpStress } from '../../tools/bench.ts';

test('bench: args are parsed', () => {
  const defaults = { mission: 1, seconds: 60, weapon: null, level: 1, only: null, count: 200, alive: false, check: false, stress: false };
  assert.deepEqual(parseArgs([]), defaults);
  assert.deepEqual(parseArgs(['8', '30']), { ...defaults, mission: 8, seconds: 30 });
  assert.deepEqual(parseArgs(['21']), { ...defaults, mission: 21 });
  assert.throws(() => parseArgs(['22']), /unknown mission/);
  assert.throws(() => parseArgs(['8', '0']), /seconds must be/);
  assert.throws(() => parseArgs(['8', 'Infinity']), /seconds must be/);
  assert.throws(() => parseArgs(['8', 'soon']), /seconds must be/);
  assert.throws(() => parseArgs(['8', '30', 'extra']), /unexpected argument/);
});

test('bench: p99 of one to a hundred', () => {
  const descending = Array.from({ length: 100 }, (_, i) => 100 - i);
  assert.equal(percentile(descending, 99), 99);
  assert.deepEqual(descending, Array.from({ length: 100 }, (_, i) => 100 - i));
  assert.equal(mean([1, 2, 3]), 2);
  assert.equal(mean([]), 0);
  assert.equal(percentile([], 99), 0);
});

test('bench: one time per tick', t => {
  const args = parseArgs(['1', '60']);
  let reads = 0;
  t.mock.method(performance, 'now', () => ++reads / 4);
  const { times } = benchRun(args);
  assert.equal(times.length, Math.round(args.seconds / DT));
  assert.ok(times.every(ms => ms === 0.25));
  assert.equal(reads, 2 * times.length, 'card picks must not read the timer');
});

test('bench: restarts after a run ends', () => {
  const args = parseArgs(['1', '181']);
  const { times, runs } = benchRun(args);
  assert.equal(times.length, Math.round(args.seconds / DT));
  assert.ok(runs >= 2);
});

test('bench: alive soldier never dies', () => {
  const soldier = { hp: 1, maxHp: 123 };
  refillHealth(soldier);
  assert.equal(soldier.hp, 123);
  const args = parseArgs(['21', '30', '--alive']);
  assert.equal(args.alive, true);
  const { times, runs } = benchRun(args);
  assert.equal(runs, 1);
  assert.equal(times.length, 900);
});

test('bench: warm-up is skipped', t => {
  const args = parseArgs(['1', '1']);
  let reads = 0;
  t.mock.method(performance, 'now', () => ++reads / 4);
  const { times, played } = benchRun(args);
  assert.equal(times.length, 30);
  assert.equal(played, times.length + 90);
  assert.equal(reads, 2 * times.length);
});

function fixedStep(ms: number, ...flags: string[]) {
  const clock = `let t=0;performance.now=()=>t+=${ms};`;
  return spawnSync(process.execPath,
    ['--import', 'data:text/javascript,' + encodeURIComponent(clock), 'tools/bench.ts', '1', '1', ...flags],
    { encoding: 'utf8' });
}

test('bench: budget verdict', () => {
  assert.equal(BUDGET_MS, 4);
  assert.equal(verdict(3.9), 'OK');
  assert.equal(verdict(4), 'OVER');
  for (const ms of [1, 4]) {
    const result = fixedStep(ms);
    assert.equal(result.status, 0, result.stderr);
    assert.ok(result.stdout.trim().endsWith(' ' + verdict(ms)), result.stdout);
  }
});

test('bench: check flag sets exit code', () => {
  assert.equal(parseArgs(['--check']).check, true);
  assert.equal(exitFor('OVER'), 1);
  assert.equal(exitFor('OK'), 0);
  for (const ms of [1, 4]) {
    const result = fixedStep(ms, '--check');
    assert.equal(result.status, exitFor(verdict(ms)), result.stderr);
    assert.ok(result.stdout.trim().endsWith(' ' + verdict(ms)));
  }
  assert.equal(fixedStep(4).status, 0);
});

test('bench: stress keeps the crowd', t => {
  const args = parseArgs(['1', '1', '--stress', '--check']);
  assert.equal(args.stress, true);
  assert.equal(args.mission, ENDLESS.id);
  assert.equal(args.alive, true);
  assert.equal(args.check, true);

  const w = createWorld(ENDLESS, 1999, expectedLoadout(ENDLESS.id));
  for (let tick = 0; tick < 15; tick++) {
    topUpStress(w);
    assert.equal(w.enemies.length, 220);
    assert.equal(w.shots.length, 300);
    for (const side of ['us', 'them']) assert.equal(w.shots.filter(s => s.side === side).length, 150);
    assert.ok(w.enemies.every(e => e.hp > 0));
    assert.ok(w.shots.every(s => s.life > 0));
    // Expire an enemy and several shots inside each step to exercise replenishment.
    w.enemies[0]!.hp = 0;
    for (const shot of w.shots.slice(0, 5)) shot.life = 0;
    step(w, { mx: 0, my: 0, pick: -1 });
    assert.ok(w.enemies.length < 220);
  }
  assert.equal(w.tick, 15);

  let reads = 0;
  t.mock.method(performance, 'now', () => ++reads / 4);
  const result = benchRun(args);
  assert.equal(result.runs, 1);
  assert.equal(result.peakEnemies, 220);
  assert.equal(result.peakShots, 300);
  assert.equal(result.times.length, 30);
  assert.equal(reads, 60);
});

test('bench: only boss respects its requested load after warm-up', () => {
  for (const count of [1, 12]) {
    const result = benchRun(parseArgs(['1', '1', '--only', 'boss', '--count', String(count)]));
    assert.equal(result.peakEnemies, count);
    assert.equal(result.times.length, 30);
  }
});
