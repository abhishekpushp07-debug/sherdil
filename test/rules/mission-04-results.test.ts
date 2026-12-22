import { test } from 'node:test';
import {
  checkMissionStars,
} from './mission-results.ts';

test('m4: stars', () => checkMissionStars(4));
