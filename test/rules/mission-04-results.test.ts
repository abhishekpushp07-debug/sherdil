import { test } from 'node:test';
import {
  checkMissionReward, checkMissionStars,
} from './mission-results.ts';

test('m4: stars', () => checkMissionStars(4));
test('progress: m4 reward', () => checkMissionReward(4, [{ kind: 'saathi', id: 'rifle' }]));
