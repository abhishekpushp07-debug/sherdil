import assert from 'node:assert/strict';
import { test } from 'node:test';
import { toliNow } from '../../src/app/toli.ts';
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
