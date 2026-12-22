import { test } from 'node:test';
import {
  checkMissionCoinReward, checkMissionCoins, checkMissionIntroductions, checkMissionReference,
  checkMissionRespect, checkMissionStars, checkMissionTip,
} from './mission-results.ts';

test('m13: stars', () => checkMissionStars(13));
test('progress: m13 reward', () => checkMissionCoinReward(13, 440));
test('economy: m13 coins', () => checkMissionCoins(13, [360,450,540,630], 72));
test('results: m13 tip', () => checkMissionTip(13, 'tip.touch'));
test('tutorial: m13 introductions', () => checkMissionIntroductions(13, ["sipahi","bunker","tez","top"]));
test('m13: reference run', () => checkMissionReference(13));
test('izzat: m13 is clean', () => checkMissionRespect(13, ["tip.none","tip.touch","tip.bullet","tip.sniper","tip.shell"]));
