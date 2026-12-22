import { test } from 'node:test';
import {
  checkMissionCoinReward, checkMissionStars,
} from './mission-results.ts';

test('m13: stars', () => checkMissionStars(13));
test('progress: m13 reward', () => checkMissionCoinReward(13, 440));
