import { test } from 'node:test';
import {
  checkMissionStars,
} from './mission-results.ts';

test('m10: stars', () => checkMissionStars(10));
