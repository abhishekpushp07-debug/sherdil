import { test } from 'node:test';
import {
  checkMissionCoinReward, checkMissionStars,
} from './mission-results.ts';

test('m16: stars', () => checkMissionStars(16));
test('progress: m16 reward', () => checkMissionCoinReward(16, 500));
