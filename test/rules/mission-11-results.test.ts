import { test } from 'node:test';
import {
  checkMissionCoinReward, checkMissionStars,
} from './mission-results.ts';

test('m11: stars', () => checkMissionStars(11));
test('progress: m11 reward', () => checkMissionCoinReward(11, 400));
