import { test } from 'node:test';
import {
  checkMissionCoins, checkMissionIntroductions, checkMissionReference, checkMissionRespect,
  checkMissionReward, checkMissionStars, checkMissionTip,
} from './mission-results.ts';

test('m3: stars', () => checkMissionStars(3));
test('progress: m3 reward', () => checkMissionReward(3, [{ kind: 'weapon', id: 'mortar' }]));
test('economy: m3 coins', () => checkMissionCoins(3, [160, 200, 240, 280], 32));
test('results: m3 tip', () => checkMissionTip(3, 'tip.none'));
test('tutorial: m3 introductions', () => checkMissionIntroductions(3, ['sipahi', 'bunker', 'tez']));
test('m3: reference run', () => checkMissionReference(3));
test('izzat: m3 is clean', () => checkMissionRespect(3, ['tip.none', 'tip.touch', 'tip.bullet']));
