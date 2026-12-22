import { test } from 'node:test';
import {
  checkMissionCoins, checkMissionReward, checkMissionStars,
} from './mission-results.ts';

test('m9: stars', () => checkMissionStars(9));
test('progress: m9 reward', () => checkMissionReward(9, [{ kind: 'saathi', id: 'gunner' }, { kind: 'saathi', id: 'medic' }]));
test('economy: m9 coins', () => checkMissionCoins(9, [280, 350, 420, 490], 56));
