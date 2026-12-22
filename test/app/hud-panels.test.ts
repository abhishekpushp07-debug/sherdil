import assert from 'node:assert/strict';
import test from 'node:test';
import { powerRows } from '../../src/render/field-panels.ts';

test('hud: power timers list active ones', () => {
  const active = powerRows({ gussa: 0.01, goli: 0, reveal: 2.3, tiranga: 6 });
  assert.deepEqual(active.map(({ key, seconds }) => [key, seconds]), [['gussa', 1], ['roshni', 3], ['tiranga', 6]]);
  for (const row of active) assert.match(row.colour, /^#[a-f\d]{6}$/i);
  assert.equal(powerRows({ gussa: 0, goli: 1, reveal: -0.01, tiranga: 0 })[0]?.key, 'goli');
  assert.deepEqual(powerRows({ gussa: 0, goli: 0, reveal: 0, tiranga: 0 }), []);
});
