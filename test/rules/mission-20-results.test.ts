import { test } from 'node:test';
import {
  checkMissionCoinReward, checkMissionCoins, checkMissionIntroductions, checkMissionReference,
  checkMissionRespect, checkMissionStars, checkMissionTip,
} from './mission-results.ts';

test('m20: stars', () => checkMissionStars(20));
test('progress: m20 reward', () => checkMissionCoinReward(20, 1000));
test('economy: m20 coins', () => checkMissionCoins(20, [500,625,750,875], 100));
test('results: m20 tip', () => checkMissionTip(20, 'tip.bullet'));
test('tutorial: m20 introductions', () => checkMissionIntroductions(20, ["sipahi","tez"]));
test('m20: reference run', () => checkMissionReference(20));
test('izzat: m20 is clean', () => checkMissionRespect(20, ["tip.none","tip.touch","tip.bullet","tip.sniper","tip.shell"]));
