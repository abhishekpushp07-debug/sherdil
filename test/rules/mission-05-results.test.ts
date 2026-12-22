import { test } from 'node:test';
import {
  checkMissionStars,
} from './mission-results.ts';

test('m5: stars', () => checkMissionStars(5));
