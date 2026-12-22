import { test } from 'node:test';
import {
  checkMissionCoins, checkMissionIntroductions, checkMissionReference, checkMissionRespect,
  checkMissionReward, checkMissionStars, checkMissionTip,
} from './mission-results.ts';

test('m9: stars', () => checkMissionStars(9));
test('progress: m9 reward', () => checkMissionReward(9, [{ kind: 'saathi', id: 'gunner' }, { kind: 'saathi', id: 'medic' }]));
test('economy: m9 coins', () => checkMissionCoins(9, [280, 350, 420, 490], 56));
test('results: m9 tip', () => checkMissionTip(9, 'tip.bullet'));
test('tutorial: m9 introductions', () => checkMissionIntroductions(9, ['sipahi']));
test('m9: reference run', () => checkMissionReference(9));
test('izzat: m9 is clean', () => checkMissionRespect(9, ['tip.none', 'tip.touch', 'tip.bullet', 'tip.sniper', 'tip.rock']));
