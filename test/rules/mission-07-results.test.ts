import { test } from 'node:test';
import {
  checkMissionStars,
} from './mission-results.ts';

test('m7: stars', () => checkMissionStars(7));
