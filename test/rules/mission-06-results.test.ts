import { test } from 'node:test';
import {
  checkMissionCoins, checkMissionIntroductions, checkMissionReference, checkMissionRespect,
  checkMissionReward, checkMissionStars, checkMissionTip,
} from './mission-results.ts';

test('m6: stars', () => checkMissionStars(6));
test('progress: m6 reward', () => checkMissionReward(6, [{ kind: 'weapon', id: 'bayonet' }]));
test('economy: m6 coins', () => checkMissionCoins(6, [220, 275, 330, 385], 44));
test('results: m6 tip', () => checkMissionTip(6, 'tip.none'));
test('tutorial: m6 introductions', () => checkMissionIntroductions(6, ['sipahi', 'tez']));
test('m6: reference run', () => checkMissionReference(6));
test('izzat: m6 is clean', () => checkMissionRespect(6, ['tip.none', 'tip.touch', 'tip.sniper']));
