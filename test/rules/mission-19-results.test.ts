import { test } from 'node:test';
import {
  checkMissionCoinReward, checkMissionCoins, checkMissionStars,
} from './mission-results.ts';

test('m19: stars', () => checkMissionStars(19));
test('progress: m19 reward', () => checkMissionCoinReward(19, 560));
test('economy: m19 coins', () => checkMissionCoins(19, [480,600,720,840], 96));
