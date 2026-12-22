import assert from 'node:assert/strict';
import { test } from 'node:test';
import { coinsForRun, endlessCoins, firstStarBonus, killCoins, lossCoins, winCoins } from '../../src/app/economy.ts';
import { ENDLESS, missionById } from '../../src/core/data/missions.ts';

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
  assert.equal(coinsForRun(ENDLESS, false, 0, 280), 28);
  assert.equal(coinsForRun(ENDLESS, false, 0, 0), 0);
  const withCoins = { ...ENDLESS, coins: 120 };
  assert.equal(coinsForRun(withCoins, true, 3, 280), 28);
  assert.equal(coinsForRun(withCoins, false, 3, 280), 28);
});
