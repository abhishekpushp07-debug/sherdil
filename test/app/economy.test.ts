import assert from 'node:assert/strict';
import { test } from 'node:test';
import { winCoins } from '../../src/app/economy.ts';
import { missionById } from '../../src/core/data/missions.ts';

test('economy: a win pays by stars', () => {
  const mission = missionById(1);
  assert.deepEqual([1, 2, 3].map(stars => winCoins(mission, stars)), [150, 180, 210]);
});
