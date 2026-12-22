import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { gearOf } from '../../src/render/draw.ts';

test('gear: follows passive levels', () => {
  for (const jacket of [0, 1, 5]) for (const helmet of [0, 1, 5]) {
    const passives = { jacket, helmet, dawai: 2 };
    assert.deepEqual(gearOf({ passives }), { jacket: jacket > 0, helmet: helmet > 0 });
  }
  const source = readFileSync(new URL('../../src/render/draw.ts', import.meta.url), 'utf8');
  assert.ok((source.match(/\bgearOf\(/g) ?? []).length >= 2);
});
