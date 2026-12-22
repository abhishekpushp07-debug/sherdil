import { test } from 'node:test';
import {
  checkMissionStars,
} from './mission-results.ts';

test('m2: stars', () => checkMissionStars(2));
