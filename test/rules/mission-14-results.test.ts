import { test } from 'node:test';
import {
  checkMissionCoinReward, checkMissionCoins, checkMissionIntroductions, checkMissionReference,
  checkMissionRespect, checkMissionStars, checkMissionTip,
} from './mission-results.ts';

test('m14: stars', () => checkMissionStars(14));
test('progress: m14 reward', () => checkMissionCoinReward(14, 460));
test('economy: m14 coins', () => checkMissionCoins(14, [380,475,570,665], 76));
test('results: m14 tip', () => checkMissionTip(14, 'tip.sniper'));
test('tutorial: m14 introductions', () => checkMissionIntroductions(14, ["sipahi","tez"]));
test('m14: reference run', () => checkMissionReference(14));
test('izzat: m14 is clean', () => checkMissionRespect(14, ["tip.none","tip.touch","tip.sniper"]));
