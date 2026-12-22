import { test } from 'node:test';
import {
  checkMissionStars,
} from './mission-results.ts';

test('m11: stars', () => checkMissionStars(11));
