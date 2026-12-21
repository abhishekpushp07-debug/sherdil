import assert from 'node:assert/strict';
import { test } from 'node:test';
import { tick } from '../../tools/tick.ts';

test('tick: ticks one pocket', () => {
  const before = [
    '# P002 tasks',
    '- [x] P002.01 Finished pocket',
    '- [ ] P002.020 A longer number',
    '- [ ] P002.02 Target pocket',
    '- [ ] P002.03 Another pocket',
    '',
    '### P002.02 Target pocket',
    'Do: Keep the description unchanged.',
    '',
  ].join('\r\n');

  assert.deepEqual(tick(before, 'P002.02'), {
    ok: true,
    text: before.replace('- [ ] P002.02 Target pocket', '- [x] P002.02 Target pocket'),
  });
  assert.deepEqual(tick(before, 'P002.01'), { ok: false, reason: 'Pocket P002.01 is already ticked' });
  assert.deepEqual(tick(before, 'P002.09'), { ok: false, reason: 'Unknown pocket P002.09' });
});

test('tick: refuses when previous is unticked', () => {
  const gap = [
    '- [ ] P002.01 First',
    '- [ ] P002.02 Second',
    '- [x] P002.03 Third',
    '- [ ] P002.04 Fourth',
  ].join('\n');
  assert.deepEqual(tick(gap, 'P002.04'), { ok: false, reason: 'Pocket P002.01 must be ticked first' });
  assert.deepEqual(tick(gap, 'P002.01'), { ok: true, text: gap.replace('- [ ] P002.01', '- [x] P002.01') });

  const afterGate = '- [x] P002.01 First\n- [x] P002.25 Gate\n- [ ] P002.26 Follow-up\n';
  assert.deepEqual(tick(afterGate, 'P002.26'), { ok: true, text: afterGate.replace('- [ ]', '- [x]') });
});
