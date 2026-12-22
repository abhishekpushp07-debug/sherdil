import { test } from 'node:test';
import {
  checkMissionCoinReward, checkMissionCoins, checkMissionStars,
} from './mission-results.ts';

test('m14: stars', () => checkMissionStars(14));
test('progress: m14 reward', () => checkMissionCoinReward(14, 460));
test('economy: m14 coins', () => checkMissionCoins(14, [380,475,570,665], 76));
