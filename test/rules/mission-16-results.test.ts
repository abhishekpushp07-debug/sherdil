import { test } from 'node:test';
import {
  checkMissionStars,
} from './mission-results.ts';

test('m16: stars', () => checkMissionStars(16));
