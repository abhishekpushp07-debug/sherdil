import { test } from 'node:test';
import {
  checkMissionCoins, checkMissionIntroductions, checkMissionReference, checkMissionRespect,
  checkMissionReward, checkMissionStars, checkMissionTip,
} from './mission-results.ts';

test('m10: stars', () => checkMissionStars(10));
test('progress: m10 reward', () => checkMissionReward(10, [{ kind: 'mode', id: 'endless' }]));
test('economy: m10 coins', () => checkMissionCoins(10, [300, 375, 450, 525], 60));
test('results: m10 tip', () => checkMissionTip(10, 'tip.bullet'));
test('tutorial: m10 introductions', () => checkMissionIntroductions(10, ['sipahi', 'tez']));
test('m10: reference run', () => checkMissionReference(10));
test('izzat: m10 is clean', () => checkMissionRespect(10, ['tip.none', 'tip.touch', 'tip.bullet', 'tip.sniper', 'tip.shell']));
