import { test } from 'node:test';
import {
  checkMissionReward, checkMissionStars,
} from './mission-results.ts';

test('m5: stars', () => checkMissionStars(5));
test('progress: m5 reward', () => checkMissionReward(5, [{ kind: 'saathi', id: 'marksman' }]));
