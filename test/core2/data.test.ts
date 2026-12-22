import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';

test('data: soldier numbers match the table', async () => {
  const { DT2, PLAYER2 } = await import('../../src/core2/data/index.ts');
  const table: Record<string, unknown> = JSON.parse(
    readFileSync(new URL('../../design2/player.json', import.meta.url), 'utf8'),
  );
  const { slots: _slots, ...numbers } = table;

  assert.deepEqual(Object.keys(numbers).sort(), [
    'crouch', 'hp', 'prone', 'refill', 'roll', 'roll_cost', 'run', 'sprint',
    'sprint_cost', 'stamina', 'swap', 'walk',
  ]);
  assert.deepEqual(PLAYER2, numbers);
  assert.equal(DT2, 1 / 30);
});
