import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import type { Cal } from '../../src/core2/ammo.ts';
import { WEAPONS2 } from '../../src/core2/data/weapons.ts';
import type { WeaponId2 } from '../../src/core2/data/weapons.ts';

test('ammo: seven calibres match the table', async () => {
  const { CALIBRES } = await import('../../src/core2/ammo.ts');
  const design = JSON.parse(readFileSync(new URL('../../design2/ammo.json', import.meta.url), 'utf8')) as {
    calibres: Record<string, { weight: number; carry: number }>;
  };
  const ids: Cal[] = ['9mm', '5.56', '7.62', '12b', '.338', '40mm', '84mm'];

  assert.deepEqual(Object.keys(CALIBRES).sort(), ids.sort());
  assert.deepEqual(CALIBRES, design.calibres);
  assert.equal(WEAPONS2.khukri.cal, null);
  const gunCalibres = new Set(Object.values(WEAPONS2).flatMap(({ cal }) => cal === null ? [] : [cal]));
  assert.deepEqual([...gunCalibres].sort(), ids);
});

test('ammo: a weapon takes only its calibre', async () => {
  const { accepts, calOf } = await import('../../src/core2/ammo.ts');
  const weapons = JSON.parse(readFileSync(new URL('../../design2/weapons.json', import.meta.url), 'utf8')) as
    { id: WeaponId2; cal: Cal | null }[];
  const { calibres } = JSON.parse(readFileSync(new URL('../../design2/ammo.json', import.meta.url), 'utf8')) as {
    calibres: Record<Cal, unknown>;
  };
  const ids = Object.keys(calibres) as Cal[];
  assert.deepEqual(Object.keys(WEAPONS2).sort(), weapons.map(({ id }) => id).sort());
  assert.equal(weapons.length, 12);
  assert.equal(ids.length, 7);

  for (const { id, cal: expected } of weapons) {
    assert.equal(calOf(id), expected, id);
    for (const cal of ids) {
      assert.equal(accepts(id, cal), expected === cal, `${id} and ${cal}`);
    }
  }
  assert.equal(calOf('khukri'), null);
  // @ts-expect-error A string outside Cal is not an ammunition calibre.
  assert.equal(accepts('pistol', 'not-a-calibre'), false);
});
