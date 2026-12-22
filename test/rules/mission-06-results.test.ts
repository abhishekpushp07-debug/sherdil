import { test } from 'node:test';
import {
  checkMissionReward, checkMissionStars,
} from './mission-results.ts';

test('m6: stars', () => checkMissionStars(6));
test('progress: m6 reward', () => checkMissionReward(6, [{ kind: 'weapon', id: 'bayonet' }]));
