import { test } from 'node:test';
import {
  checkMissionCoinReward, checkMissionCoins, checkMissionIntroductions, checkMissionReference,
  checkMissionRespect, checkMissionStars, checkMissionTip,
} from './mission-results.ts';

test('m16: stars', () => checkMissionStars(16));
test('progress: m16 reward', () => checkMissionCoinReward(16, 500));
test('economy: m16 coins', () => checkMissionCoins(16, [420,525,630,735], 84));
test('results: m16 tip', () => checkMissionTip(16, 'tip.none'));
test('tutorial: m16 introductions', () => checkMissionIntroductions(16, ["sipahi"]));
test('m16: reference run', () => checkMissionReference(16));
test('izzat: m16 is clean', () => checkMissionRespect(16, ["tip.none","tip.touch","tip.sniper","tip.shell"]));
