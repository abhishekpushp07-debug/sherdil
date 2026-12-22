import { test } from 'node:test';
import {
  checkMissionStars,
} from './mission-results.ts';

test('m19: stars', () => checkMissionStars(19));
