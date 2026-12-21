import assert from 'node:assert/strict';
import { test } from 'node:test';
import { nextPocket } from '../../tools/next-pocket.ts';

test('next-pocket: returns first unticked block', () => {
  const middle = '### P010.02  Second pocket   [SOL] [T1]\nGoal:   Verify the parser.';
  const last = '### P010.03  Third pocket   [SOL] [T0]\nGoal:   Verify the command.';
  const text = [
    '# P010 Test phase: tasks',
    '- [x] P010.01 [SOL] [T5] First pocket\n- [ ] P010.02 [SOL] [T1] Second pocket\n- [ ] P010.03 [SOL] [T0] Third pocket',
    '### P010.01  First pocket   [SOL] [T5]\nGoal:   Establish a sample.',
    middle,
    last,
  ].join('\n\n');

  assert.equal(nextPocket(text), middle);
  const onlyLast = text.replace('- [ ] P010.02', '- [x] P010.02');
  assert.equal(nextPocket(onlyLast), last);
  assert.equal(nextPocket(onlyLast.replace('- [ ] P010.03', '- [x] P010.03')), undefined);
});
