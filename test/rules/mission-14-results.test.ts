import { test } from 'node:test';
import {
  checkMissionCoinReward, checkMissionStars,
} from './mission-results.ts';

test('m14: stars', () => checkMissionStars(14));
test('progress: m14 reward', () => checkMissionCoinReward(14, 460));
