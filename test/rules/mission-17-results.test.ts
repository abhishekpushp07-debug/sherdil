import { test } from 'node:test';
import {
  checkMissionStars,
} from './mission-results.ts';

test('m17: stars', () => checkMissionStars(17));
