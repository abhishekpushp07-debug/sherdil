import { test } from 'node:test';
import {
  checkMissionCoinReward, checkMissionStars,
} from './mission-results.ts';

test('m17: stars', () => checkMissionStars(17));
test('progress: m17 reward', () => checkMissionCoinReward(17, 520));
