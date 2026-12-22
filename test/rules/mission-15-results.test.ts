import { test } from 'node:test';
import {
  checkMissionStars,
} from './mission-results.ts';

test('m15: stars', () => checkMissionStars(15));
