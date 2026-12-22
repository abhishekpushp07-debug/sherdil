import { test } from 'node:test';
import {
  checkMissionCoinReward, checkMissionCoins, checkMissionStars,
} from './mission-results.ts';

test('m15: stars', () => checkMissionStars(15));
test('progress: m15 reward', () => checkMissionCoinReward(15, 480));
test('economy: m15 coins', () => checkMissionCoins(15, [400,500,600,700], 80));
