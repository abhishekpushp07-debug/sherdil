import { test } from 'node:test';
import {
  checkMissionStars,
} from './mission-results.ts';

test('m6: stars', () => checkMissionStars(6));
