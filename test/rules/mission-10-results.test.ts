import { test } from 'node:test';
import {
  checkMissionReward, checkMissionStars,
} from './mission-results.ts';

test('m10: stars', () => checkMissionStars(10));
test('progress: m10 reward', () => checkMissionReward(10, [{ kind: 'mode', id: 'endless' }]));
