import { test } from 'node:test';
import {
  checkMissionCoinReward, checkMissionCoins, checkMissionStars,
} from './mission-results.ts';

test('m13: stars', () => checkMissionStars(13));
test('progress: m13 reward', () => checkMissionCoinReward(13, 440));
test('economy: m13 coins', () => checkMissionCoins(13, [360,450,540,630], 72));
