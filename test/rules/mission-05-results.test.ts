import { test } from 'node:test';
import {
  checkMissionCoins, checkMissionReward, checkMissionStars,
} from './mission-results.ts';

test('m5: stars', () => checkMissionStars(5));
test('progress: m5 reward', () => checkMissionReward(5, [{ kind: 'saathi', id: 'marksman' }]));
test('economy: m5 coins', () => checkMissionCoins(5, [200, 250, 300, 350], 40));
