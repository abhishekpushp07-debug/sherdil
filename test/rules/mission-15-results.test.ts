import { test } from 'node:test';
import {
  checkMissionCoinReward, checkMissionStars,
} from './mission-results.ts';

test('m15: stars', () => checkMissionStars(15));
test('progress: m15 reward', () => checkMissionCoinReward(15, 480));
