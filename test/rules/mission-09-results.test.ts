import { test } from 'node:test';
import {
  checkMissionReward, checkMissionStars,
} from './mission-results.ts';

test('m9: stars', () => checkMissionStars(9));
test('progress: m9 reward', () => checkMissionReward(9, [{ kind: 'saathi', id: 'gunner' }, { kind: 'saathi', id: 'medic' }]));
