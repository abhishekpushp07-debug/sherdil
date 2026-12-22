import { test } from 'node:test';
import {
  checkMissionCoinReward, checkMissionStars,
} from './mission-results.ts';

test('m18: stars', () => checkMissionStars(18));
test('progress: m18 reward', () => checkMissionCoinReward(18, 540));
