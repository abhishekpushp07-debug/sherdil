import { test } from 'node:test';
import {
  checkMissionCoinReward, checkMissionStars,
} from './mission-results.ts';

test('m20: stars', () => checkMissionStars(20));
test('progress: m20 reward', () => checkMissionCoinReward(20, 1000));
