import { test } from 'node:test';
import {
  checkMissionReward, checkMissionStars,
} from './mission-results.ts';

test('m7: stars', () => checkMissionStars(7));
test('progress: m7 reward', () => checkMissionReward(7, [{ kind: 'weapon', id: 'bofors' }]));
