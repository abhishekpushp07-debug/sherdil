import { test } from 'node:test';
import {
  checkMissionCoins, checkMissionIntroductions, checkMissionReference, checkMissionRespect, checkMissionReward, checkMissionStars, checkMissionTip,
} from './mission-results.ts';

test('m1: stars', () => checkMissionStars(1));
test('progress: m1 reward', () => checkMissionReward(1, [{ kind: 'weapon', id: 'lmg' }]));
test('economy: m1 coins', () => checkMissionCoins(1, [120, 150, 180, 210], 24));
test('results: m1 tip', () => checkMissionTip(1, 'tip.none'));
test('tutorial: m1 introductions', () => checkMissionIntroductions(1, ['sipahi']));
test('m1: reference run', () => checkMissionReference(1));
test('izzat: m1 is clean', () => checkMissionRespect(1, ['tip.none', 'tip.touch']));
