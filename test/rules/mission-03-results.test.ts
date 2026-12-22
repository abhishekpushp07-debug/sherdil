import { test } from 'node:test';
import {
  checkMissionReward, checkMissionStars,
} from './mission-results.ts';

test('m3: stars', () => checkMissionStars(3));
test('progress: m3 reward', () => checkMissionReward(3, [{ kind: 'weapon', id: 'mortar' }]));
