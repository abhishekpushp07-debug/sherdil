import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import type { Cal } from '../../src/core2/ammo.ts';
import { WEAPONS2 } from '../../src/core2/data/weapons.ts';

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
