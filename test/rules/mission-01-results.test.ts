import { test } from 'node:test';
import { checkMissionCoins, checkMissionReward, checkMissionStars } from './mission-results.ts';

test('m1: stars', () => checkMissionStars(1));
test('progress: m1 reward', () => checkMissionReward(1, [{ kind: 'weapon', id: 'lmg' }]));
test('economy: m1 coins', () => checkMissionCoins(1, [120, 150, 180, 210], 24));
