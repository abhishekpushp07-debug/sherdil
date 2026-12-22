import { test } from 'node:test';
import {
  checkMissionStars,
} from './mission-results.ts';

test('m20: stars', () => checkMissionStars(20));
