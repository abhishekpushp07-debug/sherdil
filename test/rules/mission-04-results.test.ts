import { test } from 'node:test';
import {
  checkMissionCoins, checkMissionIntroductions, checkMissionReference, checkMissionRespect,
  checkMissionReward, checkMissionStars, checkMissionTip,
} from './mission-results.ts';

test('m4: stars', () => checkMissionStars(4));
test('progress: m4 reward', () => checkMissionReward(4, [{ kind: 'saathi', id: 'rifle' }]));
test('economy: m4 coins', () => checkMissionCoins(4, [180, 225, 270, 315], 36));
test('results: m4 tip', () => checkMissionTip(4, 'tip.touch'));
test('tutorial: m4 introductions', () => checkMissionIntroductions(4, ['sipahi', 'tez']));
test('m4: reference run', () => checkMissionReference(4));
test('izzat: m4 is clean', () => checkMissionRespect(4, ['tip.none', 'tip.touch']));
