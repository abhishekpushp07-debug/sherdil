import { test } from 'node:test';
import {
  checkMissionStars,
} from './mission-results.ts';

test('m9: stars', () => checkMissionStars(9));
