import { test } from 'node:test';
import {
  checkMissionCoinReward, checkMissionStars,
} from './mission-results.ts';

test('m12: stars', () => checkMissionStars(12));
test('progress: m12 reward', () => checkMissionCoinReward(12, 420));
