import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';

test('weapons: core2 numbers equal the table', async () => {
  const { WEAPONS2 } = await import('../../src/core2/data/weapons.ts');
  const design = JSON.parse(readFileSync(new URL('../../design2/weapons.json', import.meta.url), 'utf8')) as
    ({ id: string; name: string; feel: string; role: string } & Record<string, unknown>)[];
  const expected = Object.fromEntries(design.map(({ id, name, feel, role, ...balance }) => [id, balance]));

  assert.equal(design.length, 12);
  assert.equal(Object.keys(expected).length, 12);
  assert.deepEqual(WEAPONS2, expected);
  assert.equal(WEAPONS2.khukri.cal, null);
});

test('weapons: modes and defaults', async () => {
  const { WEAPONS2, fireModes2, defaultFireMode2 } = await import('../../src/core2/data/weapons.ts');
  const expected = {
    khukri: [[], null],
    pistol: [['single'], 'single'],
    smg: [['single', 'burst', 'auto'], 'burst'],
    shotgun: [['single'], 'single'],
    insas: [['single', 'burst'], 'burst'],
    ak: [['single', 'burst', 'auto'], 'burst'],
    carbine: [['single', 'burst', 'auto'], 'burst'],
    lmg: [['burst', 'auto'], 'burst'],
    dmr: [['single'], 'single'],
    sniper: [['single'], 'single'],
    ubgl: [['single'], 'single'],
    rocket: [['single'], 'single'],
  } as const;

  const ids = Object.keys(expected) as (keyof typeof expected)[];
  assert.deepEqual([...ids].sort(), Object.keys(WEAPONS2).sort());
  for (const id of ids) {
    const [modes, def] = expected[id];
    assert.deepEqual(fireModes2(id), modes, id);
    assert.equal(defaultFireMode2(id), def, id);
  }
  assert.deepEqual(WEAPONS2.smg.modes, ['auto', 'single']);
  assert.deepEqual(WEAPONS2.ak.modes, ['auto', 'single']);
  assert.deepEqual(WEAPONS2.lmg.modes, ['auto']);
  assert.deepEqual(WEAPONS2.ak.burst, [3, 0.4]);
});
