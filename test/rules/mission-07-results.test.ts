import { test } from 'node:test';
import {
  checkMissionCoins, checkMissionIntroductions, checkMissionReference, checkMissionRespect,
  checkMissionReward, checkMissionStars, checkMissionTip,
} from './mission-results.ts';

test('m7: stars', () => checkMissionStars(7));
test('progress: m7 reward', () => checkMissionReward(7, [{ kind: 'weapon', id: 'bofors' }]));
test('economy: m7 coins', () => checkMissionCoins(7, [240, 300, 360, 420], 48));
test('results: m7 tip', () => checkMissionTip(7, 'tip.shell'));
test('tutorial: m7 introductions', () => checkMissionIntroductions(7, ['sipahi', 'tez']));
test('m7: reference run', () => checkMissionReference(7));
test('izzat: m7 is clean', () => checkMissionRespect(7, ['tip.none', 'tip.touch', 'tip.shell']));
