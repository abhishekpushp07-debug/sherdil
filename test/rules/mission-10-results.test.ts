import { test } from 'node:test';
import {
  checkMissionCoins, checkMissionReward, checkMissionStars,
} from './mission-results.ts';

test('m10: stars', () => checkMissionStars(10));
test('progress: m10 reward', () => checkMissionReward(10, [{ kind: 'mode', id: 'endless' }]));
test('economy: m10 coins', () => checkMissionCoins(10, [300, 375, 450, 525], 60));
