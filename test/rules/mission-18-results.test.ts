import { test } from 'node:test';
import {
  checkMissionCoinReward, checkMissionCoins, checkMissionIntroductions, checkMissionReference,
  checkMissionRespect, checkMissionStars, checkMissionTip,
} from './mission-results.ts';

test('m18: stars', () => checkMissionStars(18));
test('progress: m18 reward', () => checkMissionCoinReward(18, 540));
test('economy: m18 coins', () => checkMissionCoins(18, [460,575,690,805], 92));
test('results: m18 tip', () => checkMissionTip(18, 'tip.none'));
test('tutorial: m18 introductions', () => checkMissionIntroductions(18, ["sipahi","tez"]));
test('m18: reference run', () => checkMissionReference(18));
test('izzat: m18 is clean', () => checkMissionRespect(18, ["tip.none","tip.touch","tip.sniper","tip.shell"]));
