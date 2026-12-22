import { test } from 'node:test';
import {
  checkMissionCoinReward, checkMissionCoins, checkMissionStars,
} from './mission-results.ts';

test('m20: stars', () => checkMissionStars(20));
test('progress: m20 reward', () => checkMissionCoinReward(20, 1000));
test('economy: m20 coins', () => checkMissionCoins(20, [500,625,750,875], 100));
