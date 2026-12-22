import { test } from 'node:test';
import {
  checkMissionCoinReward, checkMissionCoins, checkMissionStars,
} from './mission-results.ts';

test('m11: stars', () => checkMissionStars(11));
test('progress: m11 reward', () => checkMissionCoinReward(11, 400));
test('economy: m11 coins', () => checkMissionCoins(11, [320,400,480,560], 64));
