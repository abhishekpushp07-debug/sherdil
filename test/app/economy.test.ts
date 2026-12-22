import assert from 'node:assert/strict';
import { test } from 'node:test';
import { coinsForRun, killCoins, lossCoins, winCoins } from '../../src/app/economy.ts';
import { missionById } from '../../src/core/data/missions.ts';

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
