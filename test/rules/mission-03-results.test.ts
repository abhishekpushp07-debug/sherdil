import { test } from 'node:test';
import {
  checkMissionStars,
} from './mission-results.ts';

test('m3: stars', () => checkMissionStars(3));
