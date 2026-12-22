import { test } from 'node:test';
import {
  checkMissionCoins, checkMissionIntroductions, checkMissionReference, checkMissionRespect,
  checkMissionReward, checkMissionStars, checkMissionTip,
} from './mission-results.ts';

test('m5: stars', () => checkMissionStars(5));
test('progress: m5 reward', () => checkMissionReward(5, [{ kind: 'saathi', id: 'marksman' }]));
test('economy: m5 coins', () => checkMissionCoins(5, [200, 250, 300, 350], 40));
test('results: m5 tip', () => checkMissionTip(5, 'tip.none'));
test('tutorial: m5 introductions', () => checkMissionIntroductions(5, ['sipahi', 'tez']));
test('m5: reference run', () => checkMissionReference(5));
test('izzat: m5 is clean', () => checkMissionRespect(5, ['tip.none', 'tip.touch', 'tip.sniper']));
