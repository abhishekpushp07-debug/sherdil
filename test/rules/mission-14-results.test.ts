import { test } from 'node:test';
import {
  checkMissionStars,
} from './mission-results.ts';

test('m14: stars', () => checkMissionStars(14));
