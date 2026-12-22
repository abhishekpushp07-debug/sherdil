import { test } from 'node:test';
import {
  checkMissionCoinReward, checkMissionCoins, checkMissionIntroductions, checkMissionReference,
  checkMissionRespect, checkMissionStars, checkMissionTip,
} from './mission-results.ts';

test('m12: stars', () => checkMissionStars(12));
test('progress: m12 reward', () => checkMissionCoinReward(12, 420));
test('economy: m12 coins', () => checkMissionCoins(12, [340,425,510,595], 68));
test('results: m12 tip', () => checkMissionTip(12, 'tip.none'));
test('tutorial: m12 introductions', () => checkMissionIntroductions(12, ["sipahi","tez"]));
test('m12: reference run', () => checkMissionReference(12));
test('izzat: m12 is clean', () => checkMissionRespect(12, ["tip.none","tip.touch","tip.sniper"]));
