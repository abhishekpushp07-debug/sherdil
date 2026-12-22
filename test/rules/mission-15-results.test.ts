import { test } from 'node:test';
import {
  checkMissionCoinReward, checkMissionCoins, checkMissionIntroductions, checkMissionReference,
  checkMissionRespect, checkMissionStars, checkMissionTip,
} from './mission-results.ts';

test('m15: stars', () => checkMissionStars(15));
test('progress: m15 reward', () => checkMissionCoinReward(15, 480));
test('economy: m15 coins', () => checkMissionCoins(15, [400,500,600,700], 80));
test('results: m15 tip', () => checkMissionTip(15, 'tip.shell'));
test('tutorial: m15 introductions', () => checkMissionIntroductions(15, ["sipahi","tez"]));
test('m15: reference run', () => checkMissionReference(15));
test('izzat: m15 is clean', () => checkMissionRespect(15, ["tip.none","tip.touch","tip.sniper","tip.shell"]));
