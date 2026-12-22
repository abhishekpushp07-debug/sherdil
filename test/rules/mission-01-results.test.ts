import { test } from 'node:test';
import { checkMissionReward, checkMissionStars } from './mission-results.ts';

test('m1: stars', () => checkMissionStars(1));
test('progress: m1 reward', () => checkMissionReward(1, [{ kind: 'weapon', id: 'lmg' }]));
