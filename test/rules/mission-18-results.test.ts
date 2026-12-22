import { test } from 'node:test';
import {
  checkMissionCoinReward, checkMissionCoins, checkMissionStars,
} from './mission-results.ts';

test('m18: stars', () => checkMissionStars(18));
test('progress: m18 reward', () => checkMissionCoinReward(18, 540));
test('economy: m18 coins', () => checkMissionCoins(18, [460,575,690,805], 92));
