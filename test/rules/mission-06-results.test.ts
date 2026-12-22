import { test } from 'node:test';
import {
  checkMissionCoins, checkMissionReward, checkMissionStars,
} from './mission-results.ts';

test('m6: stars', () => checkMissionStars(6));
test('progress: m6 reward', () => checkMissionReward(6, [{ kind: 'weapon', id: 'bayonet' }]));
test('economy: m6 coins', () => checkMissionCoins(6, [220, 275, 330, 385], 44));
