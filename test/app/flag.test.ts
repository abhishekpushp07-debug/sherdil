import assert from 'node:assert/strict';
import { test } from 'node:test';
import { createFlag } from '../../src/app/flag.ts';

test('flag: controller plays the tone once', () => {
  const calls: string[] = [];
  const cut = createFlag(name => calls.push(name));
  cut.enter();
  cut.update(1);
  assert.equal(cut.tap(), false);
  cut.update(1);
  assert.equal(cut.tap(), true);
  for (let i = 0; i < 650; i++) cut.update(.01);
  assert.deepEqual(calls, ['tiranga']);
  assert.ok(cut.done && cut.tap());
  cut.enter();
  assert.ok(!cut.done && !cut.tap());
  cut.update(9);
  assert.deepEqual(calls, ['tiranga', 'tiranga']);
});
