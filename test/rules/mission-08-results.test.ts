import { test } from 'node:test';
import {
  checkMissionReward, checkMissionStars,
} from './mission-results.ts';

test('m8: stars', () => checkMissionStars(8));
test('progress: m8 reward', () => checkMissionReward(8, [{ kind: 'passive', id: 'jacket' }]));
