import { test } from 'node:test';
import {
  checkMissionCoins, checkMissionIntroductions, checkMissionReference, checkMissionRespect,
  checkMissionReward, checkMissionStars, checkMissionTip,
} from './mission-results.ts';

test('m8: stars', () => checkMissionStars(8));
test('progress: m8 reward', () => checkMissionReward(8, [{ kind: 'passive', id: 'jacket' }]));
test('economy: m8 coins', () => checkMissionCoins(8, [260, 325, 390, 455], 52));
test('results: m8 tip', () => checkMissionTip(8, 'tip.sniper'));
test('tutorial: m8 introductions', () => checkMissionIntroductions(8, ['sipahi', 'tez']));
test('m8: reference run', () => checkMissionReference(8));
test('izzat: m8 is clean', () => checkMissionRespect(8, ['tip.none', 'tip.touch', 'tip.sniper']));
