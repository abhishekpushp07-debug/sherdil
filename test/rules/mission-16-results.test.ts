import { test } from 'node:test';
import {
  checkMissionCoinReward, checkMissionCoins, checkMissionStars, checkMissionTip,
} from './mission-results.ts';

test('m16: stars', () => checkMissionStars(16));
test('progress: m16 reward', () => checkMissionCoinReward(16, 500));
test('economy: m16 coins', () => checkMissionCoins(16, [420,525,630,735], 84));
test('results: m16 tip', () => checkMissionTip(16, 'tip.none'));
