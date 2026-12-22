import { homeView } from '../../src/app/home.ts';
import { readFileSync } from 'node:fs';
import assert from 'node:assert/strict';
import { test } from 'node:test';
import { applyResult, endMission, endlessOpen, loadoutForSave, missionOpen, partTwoOpen, popupNext, recordResult, totalStars, unlocked, unlockKey, wonIds, type Unlock } from '../../src/app/progress.ts';
import { newSave } from '../../src/app/save.ts';
import { STRINGS } from '../../src/core/data/strings.ts';
import { ENDLESS, MISSIONS, STAR_UNLOCKS } from '../../src/core/data/missions.ts';
import type { EnemyKind, RunResult } from '../../src/core/types.ts';

const byKind = { sipahi: 0, tez: 0, bhaari: 0, bunker: 0, sniper: 0, top: 0, drone: 0, boss: 0 };

test('progress: main starts with the saved loadout', () => {
  const source = readFileSync(new URL('../../src/web/main.ts', import.meta.url), 'utf8');
  assert.match(source, /const loadout = loadoutForSave\(save\)/);
  assert.match(source, /createWorld\(missionById\(id\), next.seed, loadout\)/);
  assert.match(source, /createRecorder\(id, next.seed, loadout\)/);
  assert.doesNotMatch(source, /\b(?:loadoutFor|expectedLoadout)\(/);
});

function blankProgress() {
  return {
    stars: {} as Record<number, number>,
    best: {} as Record<number, { seconds: number; kills: number }>,
    endlessBest: 0,
    totals: { runs: 0, wins: 0, kills: 0, seconds: 0, byKind: { ...byKind } },
  };
}

test('story missions unlock after a win on the previous mission', () => {
  const save = { stars: { 1: 0 } };
  assert.equal(unlocked(save, 1), true);
  assert.equal(unlocked(save, 2), false);
  assert.equal(unlocked(save, ENDLESS.id), false);

  const progressed = { stars: { 1: 1, 9: 3, 10: 2 } };
  assert.equal(unlocked(progressed, 2), true);
  assert.equal(unlocked(progressed, 3), false);
  assert.equal(unlocked(progressed, 11), true);
  assert.equal(unlocked(progressed, ENDLESS.id), true);
  assert.equal(unlocked({ stars: { 20: 3 } }, ENDLESS.id), false);
});

test('progress reads ignore Endless and unknown mission ids', () => {
  const save = { stars: { 1: 2, 2: 0, 3: 3, [ENDLESS.id]: 3, 22: 2, 0: 3, 1.5: 1 } };
  assert.deepEqual(wonIds(save), [1, 3]);
  assert.equal(totalStars(save), 5);
  assert.equal(unlocked(save, 22), false);
  assert.equal(unlocked(save, 0), false);
  assert.equal(unlocked(save, 1.5), false);
});

test('mission records keep best stars, fastest wins and most kills', () => {
  const save = blankProgress();
  const missionId = 1;
  recordResult(save, { missionId, won: false, stars: 0, seconds: 10, kills: 12, byKind });
  assert.deepEqual(save.stars, {});
  assert.deepEqual(save.best[1], { seconds: 0, kills: 12 });

  recordResult(save, { missionId, won: true, stars: 2, seconds: 90, kills: 18, byKind });
  recordResult(save, { missionId, won: true, stars: 3, seconds: 92, kills: 16, byKind });
  recordResult(save, { missionId, won: true, stars: 1, seconds: 80, kills: 15, byKind });
  recordResult(save, { missionId, won: false, stars: 0, seconds: 20, kills: 17, byKind });

  assert.deepEqual(save.stars, { 1: 3 });
  assert.deepEqual(save.best[1], { seconds: 80, kills: 18 });
});

test('Endless records only its longest survival and awards no stars', () => {
  const save = blankProgress();
  const missionId = ENDLESS.id;
  recordResult(save, { missionId, won: false, stars: 0, seconds: 120, kills: 30, byKind });
  recordResult(save, { missionId, won: true, stars: 3, seconds: 90, kills: 40, byKind });
  assert.equal(save.endlessBest, 120);
  assert.deepEqual(save.stars, {});
  assert.deepEqual(save.best, {});
});

test('recording an unknown mission leaves progression intact', () => {
  const save = blankProgress();
  recordResult(save, { missionId: 22, won: true, stars: 3, seconds: 20, kills: 12, byKind });
  assert.deepEqual(save, blankProgress());
});

test('totals include both outcomes and Endless runs', () => {
  const save = blankProgress();
  const won = { ...byKind, sipahi: 9, tez: 3, boss: 1 };
  const lost = { ...byKind, sipahi: 2, tez: 1 };
  const endless = { ...byKind, bhaari: 1, bunker: 2, sniper: 3, top: 4, drone: 5 };
  recordResult(save, { missionId: 1, won: false, stars: 0, seconds: 10.5, kills: 3, byKind: lost });
  recordResult(save, { missionId: 1, won: true, stars: 2, seconds: 50.5, kills: 13, byKind: won });
  recordResult(save, { missionId: ENDLESS.id, won: false, stars: 0, seconds: 100, kills: 15, byKind: endless });

  assert.deepEqual(save.totals, {
    runs: 3, wins: 1, kills: 31, seconds: 161,
    byKind: { sipahi: 11, tez: 4, bhaari: 1, bunker: 2, sniper: 3, top: 4, drone: 5, boss: 1 },
  });
  assert.deepEqual(won, { ...byKind, sipahi: 9, tez: 3, boss: 1 });
});

function runResult(overrides: Partial<RunResult> = {}): RunResult {
  return { mission: 1, seed: 42, won: false, seconds: 120, kills: 5, damageTaken: 100, hpLeft: 0, level: 1, leaks: 0, stars: 0, ...overrides };
}

function checkKillTotals(kind: EnemyKind): void {
  const before = newSave();
  const run = runResult({ kills: 7 });
  const kills = { ...byKind, [kind]: run.kills };
  const { save } = endMission(before, run, kills);
  assert.deepEqual(save.totals.byKind, kills);
  assert.equal(save.totals.kills, before.totals.kills + 7);
  assert.equal(before.totals.byKind[kind], 0);
}

test('progress: sipahi kills are added to totals', () => checkKillTotals('sipahi'));
test('progress: tez kills are added to totals', () => checkKillTotals('tez'));
test('progress: bhaari kills are added to totals', () => checkKillTotals('bhaari'));
test('progress: bunker kills are added to totals', () => checkKillTotals('bunker'));
test('progress: sniper kills are added to totals', () => checkKillTotals('sniper'));
test('progress: top kills are added to totals', () => checkKillTotals('top'));
test('progress: drone kills are added to totals', () => checkKillTotals('drone'));
test('progress: boss kills are added to totals', () => checkKillTotals('boss'));

test('progress: popups leave the queue one at a time in order', () => {
  const queue: readonly Unlock[] = Object.freeze([{ kind: 'saathi', id: 'gunner' }, { kind: 'saathi', id: 'medic' }]);
  const first = popupNext(queue);
  assert.deepEqual(first, { item: queue[0], rest: [queue[1]] });
  assert.ok(first);
  assert.notEqual(first.rest, queue);
  assert.equal(queue.length, 2);
  const second = popupNext(first.rest);
  assert.deepEqual(second, { item: queue[1], rest: [] });
  assert.ok(second);
  assert.equal(popupNext(second.rest), null);
});

test('progress: every unlock has words in three languages', () => {
  const check = (item: Unlock, expected: string): void => {
    const key = unlockKey(item);
    assert.equal(key, expected);
    const lines = STRINGS[key];
    assert.equal(lines?.length, 3, key);
    for (const line of lines ?? []) assert.ok(line.trim(), key);
  };
  for (const { reward } of [...MISSIONS, ...STAR_UNLOCKS]) {
    if (reward.kind === 'coins') continue;
    if (reward.kind === 'saathi') {
      for (const id of reward.kinds) check({ kind: 'saathi', id }, `card.saathi.${id}`);
    } else {
      check(reward, reward.kind === 'mode' ? 'menu.endless' : `card.${reward.id}`);
    }
  }
});

test('progress: apply returns a new save and leaves the old one', () => {
  const save = newSave();
  Object.freeze(save.stars);
  Object.freeze(save.best);
  Object.freeze(save);
  const result = applyResult(save, runResult());
  assert.notEqual(result.save, save);
  assert.deepEqual(result.save, save);
  assert.deepEqual(result.unlocked, []);
  assert.deepEqual(save, newSave());
});

test('progress: a win stores its stars', () => {
  const save = newSave();
  save.coins = 45;
  save.totals.runs = 7;
  const settled = applyResult(save, runResult({ won: true, stars: 2 }));
  assert.deepEqual(settled.save.stars, { 1: 2 });
  assert.deepEqual(save.stars, {});
  assert.equal(settled.save.coins, 45);
  assert.deepEqual(settled.save.totals, save.totals);
});

test('progress: a weaker win keeps the higher stars', () => {
  for (const [first, second] of [[3, 1], [1, 3]] as const) {
    const initial = newSave();
    const previous = applyResult(initial, runResult({ won: true, stars: first })).save;
    const next = applyResult(previous, runResult({ won: true, stars: second })).save;
    assert.equal(next.stars[1], 3);
    assert.equal(previous.stars[1], first);
  }
});

test('progress: a loss changes no stars and unlocks nothing', () => {
  const initial = newSave();
  initial.stars[1] = 2;
  const { save, unlocked } = applyResult(initial, runResult({ stars: 3 }));
  assert.notEqual(save, initial);
  assert.deepEqual(save, initial);
  assert.deepEqual(save.stars, { 1: 2 });
  assert.deepEqual(unlocked, []);
});

test('progress: best keeps the better run', () => {
  const initial = newSave();
  const first = applyResult(initial, runResult({ won: true, stars: 2, seconds: 110, kills: 20 })).save;
  const faster = applyResult(first, runResult({ won: true, stars: 2, seconds: 90, kills: 10 })).save;
  const lost = applyResult(faster, runResult({ seconds: 30, kills: 50 })).save;
  assert.deepEqual(initial.best, {});
  assert.deepEqual(first.best, { 1: { seconds: 110, kills: 20 } });
  assert.deepEqual(faster.best, { 1: { seconds: 90, kills: 20 } });
  assert.deepEqual(lost.best, faster.best);
});

test('progress: endless keeps the longest time', () => {
  const initial = newSave();
  const mission = ENDLESS.id;
  const longest = applyResult(initial, runResult({ mission, seconds: 120.5 }));
  const shorter = applyResult(longest.save, runResult({ mission, won: true, stars: 3, seconds: 70 }));
  assert.equal(initial.endlessBest, 0);
  assert.equal(longest.save.endlessBest, 120.5);
  assert.equal(shorter.save.endlessBest, 120.5);
  assert.deepEqual(shorter.save.stars, {});
  assert.deepEqual(shorter.save.best, {});
  assert.deepEqual(shorter.unlocked, []);
});

test('progress: won ids and total come from stars', () => {
  const save = newSave();
  assert.deepEqual(wonIds(save), []);
  assert.equal(totalStars(save), 0);
  save.stars = { 1: 2, 2: 0, 4: 3 };
  assert.deepEqual(wonIds(save), [1, 4]);
  assert.equal(totalStars(save), 5);
});

test('progress: a new save offers INSAS only', () => {
  const save = newSave();
  assert.deepEqual(loadoutForSave(save), { weapons: ['insas'], passives: [], saathi: [] });
  save.stars[1] = 1;
  assert.deepEqual(loadoutForSave(save), { weapons: ['insas', 'lmg'], passives: [], saathi: [] });
});

test('progress: first win of mission 1 unlocks lmg', () => {
  const save = newSave();
  const finish = (mission: number) => applyResult(save, runResult({ mission, won: true, stars: 1 }));
  assert.deepEqual(finish(1).unlocked, [{ kind: 'weapon', id: 'lmg' }]);
  assert.deepEqual(finish(8).unlocked, [{ kind: 'passive', id: 'jacket' }]);
  assert.deepEqual(finish(9).unlocked, [{ kind: 'saathi', id: 'gunner' }, { kind: 'saathi', id: 'medic' }]);
  assert.deepEqual(finish(10).unlocked, [{ kind: 'mode', id: 'endless' }]);
  assert.deepEqual(finish(11).unlocked, []);
  assert.equal(finish(11).save.coins, save.coins);
  assert.deepEqual(finish(99), { save, unlocked: [] });
});

test('progress: replaying a won mission unlocks nothing', () => {
  for (const mission of [1, 9]) {
    const first = applyResult(newSave(), runResult({ mission, won: true, stars: 1 }));
    assert.ok(first.unlocked.length > 0);
    const replay = applyResult(first.save, runResult({ mission, won: true, stars: 3 }));
    assert.deepEqual(replay.unlocked, []);
    assert.equal(replay.save.stars[mission], 3);
    assert.equal(first.save.stars[mission], 1);
  }
});

test('progress: crossing six stars unlocks sniper once', () => {
  const save = newSave();
  save.stars = { 1: 2, 2: 2, 3: 1 };
  const stronger = runResult({ mission: 3, won: true, stars: 2 });
  const crossed = applyResult(save, stronger);
  assert.deepEqual(crossed.unlocked, [{ kind: 'weapon', id: 'sniper' }]);
  assert.deepEqual(applyResult(crossed.save, stronger).unlocked, []);
  assert.equal(totalStars(save), 5);

  const firstWin = newSave();
  firstWin.stars = { 2: 3, 3: 2 };
  assert.deepEqual(applyResult(firstWin, runResult({ won: true, stars: 1 })).unlocked, [
    { kind: 'weapon', id: 'lmg' }, { kind: 'weapon', id: 'sniper' },
  ]);

  const nineStars = newSave();
  nineStars.stars = { 1: 3, 2: 2, 3: 2, 4: 2 };
  const tenStars = applyResult(nineStars, runResult({ mission: 4, won: true, stars: 3 }));
  assert.deepEqual(tenStars.unlocked, [{ kind: 'passive', id: 'helmet' }]);

  const thirteenStars = newSave();
  thirteenStars.stars = { 1: 3, 2: 3, 3: 3, 4: 3, 5: 1 };
  const fourteenStars = applyResult(thirteenStars, runResult({ mission: 5, won: true, stars: 2 }));
  assert.deepEqual(fourteenStars.unlocked, [{ kind: 'passive', id: 'dawai' }]);
});

test('progress: part two opens after mission 10', () => {
  const save = newSave();
  assert.equal(missionOpen(save, 1), true);
  save.stars[1] = 1;
  assert.equal(missionOpen(save, 3), false);
  for (let id = 2; id <= 9; id++) save.stars[id] = 3;
  assert.equal(partTwoOpen(save), false);
  assert.equal(missionOpen(save, 11), false);
  save.stars[11] = 3;
  assert.equal(missionOpen(save, 12), false);
  save.stars[10] = 1;
  assert.equal(partTwoOpen(save), true);
  assert.equal(missionOpen(save, 12), true);
  assert.equal(missionOpen(save, ENDLESS.id), false);
});

test('progress: endless opens only after mission 10', () => {
  const save = newSave();
  assert.equal(endlessOpen(save), false);
  for (let id = 1; id < 10; id++) save.stars[id] = 3;
  assert.equal(endlessOpen(save), false);
  save.stars[10] = 1;
  assert.equal(endlessOpen(save), true);
});

test('progress: home uses the endless gate', () => {
  for (const wins of [0, 9, 10]) {
    const save = newSave();
    for (let id = 1; id <= wins; id++) save.stars[id] = 1;
    assert.equal(homeView(save, '2026-01-01').endlessOpen, endlessOpen(save));
  }
  const source = readFileSync(new URL('../../src/app/home.ts', import.meta.url), 'utf8');
  assert.match(source, /from '.\/progress.ts'/);
});

test('progress: end of mission unlocks once', () => {
  const first = newSave();
  const won = runResult({ won: true, stars: 3, kills: 10 });
  const counts = { ...byKind, sipahi: 10 };
  const result = endMission(first, won, counts);
  assert.deepEqual(result.unlocked, [{ kind: 'weapon', id: 'lmg' }]);
  assert.equal(result.save.stars[1], 3);
  assert.equal(result.save.totals.runs, 1);
  assert.equal(result.save.totals.wins, 1);
  assert.equal(result.save.totals.byKind.sipahi, 10);
  assert.equal(first.totals.runs, 0);
  const again = endMission(result.save, { ...won, stars: 1 }, counts);
  assert.deepEqual(again.unlocked, []);
  assert.equal(again.save.totals.runs, 2);
  assert.equal(again.save.stars[1], 3);
  const rejected = endMission(first, won, { ...counts, sipahi: -1 });
  assert.equal(rejected.save, first);
  assert.deepEqual(rejected.unlocked, []);
  const main = readFileSync(new URL('../../src/web/main.ts', import.meta.url), 'utf8');
  assert.equal(main.match(/\bendMission\(/g)?.length, 1);
  assert.doesNotMatch(main, /\bfinishMission\(/);
});
