import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { coinsForRun, doubleCoins, endlessCoins, firstStarBonus, formatCoins, killCoins, lossCoins, settle, winCoins } from '../../src/app/economy.ts';
import { endMission } from '../../src/app/progress.ts';
import { newSave, recordStars } from '../../src/app/save.ts';
import { ENDLESS, missionById, MISSIONS } from '../../src/core/data/missions.ts';

test('economy: main settles before progress', () => {
  const code = readFileSync(new URL('../../src/web/main.ts', import.meta.url), 'utf8');
  const pay = code.indexOf('settle(save, world.m, summary.won, summary.stars, summary.kills, summary.seconds)');
  assert.ok(pay > code.indexOf('runRecorded = true;') && pay > 0);
  assert.ok(code.indexOf('endMission(earnings.save, run, summary.byKind)') > pay);
  assert.equal(code.match(/\bsettle\(/g)?.length, 1);
});

test('economy: a win pays by stars', () => {
  const mission = missionById(1);
  assert.deepEqual([1, 2, 3].map(stars => winCoins(mission, stars)), [150, 180, 210]);
});

test('economy: every ten kills pay one coin', () => {
  assert.deepEqual([-10, 0, 9, 10, 19, 650].map(killCoins), [0, 0, 0, 1, 1, 65]);
});

test('economy: a loss pays a fifth of the mission coins', () => {
  assert.equal(lossCoins(missionById(1)), 24);
  assert.equal(lossCoins(missionById(20)), 100);
});

test('economy: coinsForRun covers win and loss', () => {
  const mission = missionById(1);
  assert.equal(coinsForRun(mission, true, 3, 280), 238);
  assert.equal(coinsForRun(mission, false, 3, 280), 52);
});

test('economy: coins are never negative', () => {
  const mission = missionById(1);
  assert.equal(coinsForRun(mission, true, -3, -20), 120);
  assert.equal(coinsForRun(mission, true, 9, 0), 210);
  assert.equal(coinsForRun({ ...mission, coins: -10 }, false, 0, -20), 0);
  assert.equal(coinsForRun(mission, true, NaN, 280), 0);
  assert.equal(coinsForRun(mission, true, 3, NaN), 0);
  assert.equal(coinsForRun({ ...mission, coins: Infinity }, true, 3, 280), 0);
  assert.equal(coinsForRun(mission, false, NaN, 0), 24);
  assert.equal(winCoins(mission, NaN), 0);
  assert.equal(killCoins(NaN), 0);
  assert.equal(lossCoins({ ...mission, coins: NaN }), 0);
});

test('economy: only new stars pay fifty', () => {
  assert.equal(firstStarBonus(0, 3), 150);
  assert.equal(firstStarBonus(2, 3), 50);
  assert.equal(firstStarBonus(2, 2), 0);
  assert.equal(firstStarBonus(3, 1), 0);
  assert.equal(firstStarBonus(2.5, 4), 50);
  assert.equal(firstStarBonus(2, NaN), 0);
});

test('economy: endless pays by kills only', () => {
  assert.equal(endlessCoins(280), 28);
});

test('endless: coins are one per two seconds', () => {
  const save = { ...newSave(), coins: 7 };
  const mission = { ...ENDLESS, coins: 120 };
  for (const [seconds, coins] of [[0, 0], [1, 0], [2, 1], [601, 300]] as const) {
    const paid = settle(save, mission, false, 3, 1000, seconds);
    assert.equal(paid.save.coins, 7 + coins);
    assert.equal(paid.earned, coins);
    assert.equal(paid.starBonus, 0);
    assert.equal(paid.missionBonus, 0);
  }
});

test('economy: coin table wins for all twenty missions', () => {
  const expected = [
    [120, 150, 180, 210],
    [140, 175, 210, 245],
    [160, 200, 240, 280],
    [180, 225, 270, 315],
    [200, 250, 300, 350],
    [220, 275, 330, 385],
    [240, 300, 360, 420],
    [260, 325, 390, 455],
    [280, 350, 420, 490],
    [300, 375, 450, 525],
    [320, 400, 480, 560],
    [340, 425, 510, 595],
    [360, 450, 540, 630],
    [380, 475, 570, 665],
    [400, 500, 600, 700],
    [420, 525, 630, 735],
    [440, 550, 660, 770],
    [460, 575, 690, 805],
    [480, 600, 720, 840],
    [500, 625, 750, 875],
  ];
  for (const [index, row] of expected.entries()) {
    const mission = missionById(index + 1);
    const actual = [0, 1, 2, 3].map(stars => coinsForRun(mission, true, stars, 0));
    assert.deepEqual(actual, row, `mission ${index + 1} win coins`);
  }
});

test('economy: coin table losses for all twenty missions', () => {
  const expected = [24, 28, 32, 36, 40, 44, 48, 52, 56, 60, 64, 68, 72, 76, 80, 84, 88, 92, 96, 100];
  assert.equal(MISSIONS.length, expected.length);
  const actual = MISSIONS.map((mission, index) => {
    assert.equal(mission.id, index + 1);
    return coinsForRun(mission, false, 0, 0);
  });
  assert.deepEqual(actual, expected);
});

test('economy: settle adds run coins and star bonus', () => {
  const before = { ...newSave(), coins: 70, stars: { 1: 1 } };
  const settled = settle(Object.freeze(before), missionById(1), true, 3, 280);
  assert.deepEqual({ earned: settled.earned, runCoins: settled.runCoins, starBonus: settled.starBonus }, {
    earned: 338, runCoins: 238, starBonus: 100,
  });
  assert.equal(settled.save.coins, 408);
  assert.equal(before.coins, 70);
  assert.deepEqual(settled.save.stars, { 1: 1 });
  assert.equal(settle(before, missionById(1), false, 3, 280).starBonus, 0);
  assert.equal(settle(before, ENDLESS, true, 3, 280, 56).earned, 28);
  assert.equal(settle({ ...before, coins: -30 }, ENDLESS, false, 0, 0).save.coins, 0);
});

test('economy: a first win pays the bonus reward once', () => {
  const mission = missionById(11);
  const before = newSave();
  const first = settle(before, mission, true, 1, 0);
  assert.equal(first.missionBonus, 400);
  assert.equal(first.earned, 850);
  assert.equal(first.save.coins, 850);

  const recorded = recordStars(first.save, mission.id, 1);
  const replay = settle(recorded, mission, true, 1, 0);
  assert.equal(replay.missionBonus, 0);
  assert.equal(replay.earned, 400);
  assert.equal(replay.save.coins, 1250);
  assert.equal(settle(before, mission, false, 0, 0).missionBonus, 0);
  assert.equal(settle(before, mission, true, 0, 0).missionBonus, 0);
});

test('economy: totals count once per run', () => {
  const initial = newSave();
  const emptyKinds = initial.totals.byKind;
  const won = { mission: 1, won: true, stars: 3, kills: 9, seconds: 80.5 };
  const paidWin = settle(initial, missionById(won.mission), won.won, won.stars, won.kills);
  assert.deepEqual(paidWin.save.totals, initial.totals);
  const first = endMission(paidWin.save, won, { ...emptyKinds, sipahi: 6, tez: 3 });

  const lost = { mission: 2, won: false, stars: 0, kills: 4, seconds: 12.25 };
  const paidLoss = settle(first.save, missionById(lost.mission), lost.won, lost.stars, lost.kills);
  assert.deepEqual(paidLoss.save.totals, first.save.totals);
  const final = endMission(paidLoss.save, lost, { ...emptyKinds, sipahi: 2, bhaari: 2 });
  assert.deepEqual(final.save.totals, {
    runs: 2, wins: 1, kills: 13, seconds: 92.75,
    byKind: { sipahi: 8, tez: 3, bhaari: 2, bunker: 0, sniper: 0, top: 0, drone: 0, boss: 0 },
  });
  assert.equal(final.save.coins, paidLoss.save.coins);
});

test('economy: doubling works once per run', () => {
  const save = { ...newSave(), coins: 500 };
  const first = doubleCoins(Object.freeze(save), 238, false);
  assert.equal(first.doubled, true);
  assert.equal(first.save.coins, 738);
  assert.equal(save.coins, 500);

  const second = doubleCoins(first.save, 238, first.doubled);
  assert.equal(second.save, first.save);
  assert.equal(second.doubled, true);
  assert.deepEqual(doubleCoins(save, -1, false), { save, doubled: false });
  assert.deepEqual(doubleCoins(save, NaN, false), { save, doubled: false });
});

test('economy: large numbers get commas', () => {
  assert.deepEqual([0, 999, 1000, 1234567].map(formatCoins), ['0', '999', '1,000', '1,234,567']);
  assert.deepEqual([-1234, NaN, Infinity, 1234.9].map(formatCoins), ['0', '0', '0', '1,234']);
});

test('economy: full wallets never report a rejected payment', () => {
  const top = Number.MAX_SAFE_INTEGER;
  const before = { ...newSave(), coins: top - 1 };
  const rejected = settle(before, missionById(11), true, 1, 0);
  assert.deepEqual(rejected, { save: before, earned: 0, runCoins: 0, starBonus: 0, missionBonus: 0 });
  const last = settle(before, ENDLESS, false, 0, 10, 2);
  assert.equal(last.save.coins, top);
  assert.equal(last.earned, 1);
  assert.deepEqual(doubleCoins(last.save, 1, false), { save: last.save, doubled: false });
});
