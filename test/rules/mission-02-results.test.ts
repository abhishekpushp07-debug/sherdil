import { test } from 'node:test';
import {
  checkMissionReward, checkMissionStars,
} from './mission-results.ts';

test('m2: stars', () => checkMissionStars(2));
test('progress: m2 reward', () => checkMissionReward(2, [{ kind: 'weapon', id: 'grenade' }]));
