import { test } from 'node:test';
import {
  checkMissionStars,
} from './mission-results.ts';

test('m12: stars', () => checkMissionStars(12));
