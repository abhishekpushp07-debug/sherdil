import { test } from 'node:test';
import {
  checkMissionCoinReward, checkMissionCoins, checkMissionStars, checkMissionTip,
} from './mission-results.ts';

test('m17: stars', () => checkMissionStars(17));
test('progress: m17 reward', () => checkMissionCoinReward(17, 520));
test('economy: m17 coins', () => checkMissionCoins(17, [440,550,660,770], 88));
test('results: m17 tip', () => checkMissionTip(17, 'tip.shell'));
