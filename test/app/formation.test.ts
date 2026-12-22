import { readFileSync } from 'node:fs';
import assert from 'node:assert/strict';
import { test } from 'node:test';
import { SAATHI_ORDER } from '../../src/core/data/arsenal.ts';
import { BAND, squadOrder } from '../../src/render/draw.ts';

test('formation: four band colours differ and cover the complete squad', () => {
  assert.deepEqual(Object.keys(BAND).sort(), [...SAATHI_ORDER].sort());
  assert.equal(new Set(Object.values(BAND)).size, 4);
  for (const kind of SAATHI_ORDER) assert.match(BAND[kind], /^#[a-f0-9]{6}$/i);
});

test('formation: draw order sorts by depth without changing the formation or swapping ties', () => {
  const members = SAATHI_ORDER.map((kind, index) => ({
    kind, cd: 0, pos: { x: index, y: [23, 17, 45, 3][index]! },
  }));
  const order = squadOrder(members);
  assert.deepEqual(order.map(s => s.kind), ['medic', 'marksman', 'rifle', 'gunner']);
  assert.deepEqual(members.map(s => s.kind), SAATHI_ORDER);
  members[1]!.pos.y = members[0]!.pos.y;
  assert.deepEqual(squadOrder(members).map(s => s.kind), ['medic', 'rifle', 'marksman', 'gunner']);
  const source = readFileSync(new URL('../../src/render/draw.ts', import.meta.url), 'utf8');
  assert.ok((source.match(/\bsquadOrder\(/g) ?? []).length >= 2);
});
