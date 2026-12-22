import { test } from 'node:test';
import {
  checkMissionStars,
} from './mission-results.ts';

test('m8: stars', () => checkMissionStars(8));
