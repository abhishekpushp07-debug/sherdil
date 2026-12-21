import assert from 'node:assert/strict';
import { test } from 'node:test';
import { formatProblem, validateAll, type Problem } from '../../tools/validate-data.ts';

test('validate: clean data has no problems', () => {
  assert.deepEqual(validateAll(), []);

  const problem: Problem = { table: 'missions', id: 2, message: 'start lies\noutside the map' };
  assert.equal(formatProblem(problem), 'missions[2]: start lies outside the map');
});
