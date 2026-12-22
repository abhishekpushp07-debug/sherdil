import { test } from 'node:test';
import {
  checkMissionCoinReward, checkMissionCoins, checkMissionIntroductions, checkMissionReference,
  checkMissionRespect, checkMissionStars, checkMissionTip,
} from './mission-results.ts';

test('m11: stars', () => checkMissionStars(11));
test('progress: m11 reward', () => checkMissionCoinReward(11, 400));
test('economy: m11 coins', () => checkMissionCoins(11, [320,400,480,560], 64));
test('results: m11 tip', () => checkMissionTip(11, 'tip.none'));
test('tutorial: m11 introductions', () => checkMissionIntroductions(11, ["sipahi","tez"]));
test('m11: reference run', () => checkMissionReference(11));
test('izzat: m11 is clean', () => checkMissionRespect(11, ["tip.none","tip.touch","tip.sniper","tip.shell"]));
