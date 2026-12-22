import { test } from 'node:test';
import {
  checkMissionCoinReward, checkMissionCoins, checkMissionIntroductions, checkMissionReference,
  checkMissionRespect, checkMissionStars, checkMissionTip,
} from './mission-results.ts';

test('m19: stars', () => checkMissionStars(19));
test('progress: m19 reward', () => checkMissionCoinReward(19, 560));
test('economy: m19 coins', () => checkMissionCoins(19, [480,600,720,840], 96));
test('results: m19 tip', () => checkMissionTip(19, 'tip.sniper'));
test('tutorial: m19 introductions', () => checkMissionIntroductions(19, ["sipahi","sniper"]));
test('m19: reference run', () => checkMissionReference(19));
test('izzat: m19 is clean', () => checkMissionRespect(19, ["tip.none","tip.touch","tip.bullet","tip.sniper","tip.rock"]));
