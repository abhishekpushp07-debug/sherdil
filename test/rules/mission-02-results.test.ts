import { test } from 'node:test';
import {
  checkMissionCoins, checkMissionIntroductions, checkMissionReference, checkMissionRespect,
  checkMissionReward, checkMissionStars, checkMissionTip,
} from './mission-results.ts';

test('m2: stars', () => checkMissionStars(2));
test('progress: m2 reward', () => checkMissionReward(2, [{ kind: 'weapon', id: 'grenade' }]));
test('economy: m2 coins', () => checkMissionCoins(2, [140, 175, 210, 245], 28));
test('results: m2 tip', () => checkMissionTip(2, 'tip.none'));
test('tutorial: m2 introductions', () => checkMissionIntroductions(2, ['sipahi', 'tez']));
test('m2: reference run', () => checkMissionReference(2));
test('izzat: m2 is clean', () => checkMissionRespect(2, ['tip.none', 'tip.touch']));
