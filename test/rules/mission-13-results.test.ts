import { test } from 'node:test';
import {
  checkMissionStars,
} from './mission-results.ts';

test('m13: stars', () => checkMissionStars(13));
