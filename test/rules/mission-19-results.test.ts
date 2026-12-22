import { test } from 'node:test';
import {
  checkMissionCoinReward, checkMissionStars,
} from './mission-results.ts';

test('m19: stars', () => checkMissionStars(19));
test('progress: m19 reward', () => checkMissionCoinReward(19, 560));
