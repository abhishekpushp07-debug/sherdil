import assert from 'node:assert/strict';
import { test } from 'node:test';
import { toliNow, toliOnWin } from '../../src/app/toli.ts';
import { ENDLESS } from '../../src/core/data/missions.ts';
import type { SaathiKind } from '../../src/core/types.ts';

function members(...kinds: SaathiKind[]) {
  return kinds.map((kind) => ({ kind }));
}

test('toli: poori toli and mazboot toli', () => {
  const full = members('medic', 'marksman', 'rifle', 'gunner');
  const partial = members('rifle', 'rifle', 'marksman', 'gunner');
  assert.deepEqual(toliNow({ saathi: full, saathiLevel: 3 }), ['poori_toli']);
  assert.deepEqual(toliNow({ saathi: full, saathiLevel: 5 }), ['poori_toli', 'toli_5']);
  assert.deepEqual(toliNow({ saathi: partial, saathiLevel: 5 }), ['toli_5']);
  assert.deepEqual(toliNow({ saathi: [], saathiLevel: 5 }), []);
});

test('toli: akela needs a solo campaign win from mission five', () => {
  const solo = { m: { id: 5 }, status: 'won', saathi: [] } as const;
  assert.deepEqual(toliOnWin(solo), ['akela']);
  assert.deepEqual(toliOnWin({ ...solo, m: { id: 20 } }), ['akela']);
  assert.deepEqual(toliOnWin({ ...solo, m: { id: 4 } }), []);
  assert.deepEqual(toliOnWin({ ...solo, m: { id: ENDLESS.id } }), []);
  assert.deepEqual(toliOnWin({ ...solo, status: 'lost' }), []);
  assert.deepEqual(toliOnWin({ ...solo, saathi: members('rifle') }), []);
});
