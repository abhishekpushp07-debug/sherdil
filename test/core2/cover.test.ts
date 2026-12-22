import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import type { CoverKind, CoverMaterial } from '../../src/core2/data/index.ts';
import { SCENARIOS } from '../../src/core2/scenarios/index.ts';
import type { Cover, Shape } from '../../src/core2/types.ts';
import { createWorld2 } from '../../src/core2/world.ts';

test('cover: 15 kinds match the table', async () => {
  const { COVER_KINDS } = await import('../../src/core2/data/index.ts');
  const { makeCover } = await import('../../src/core2/cover.ts');
  const { kinds }: { kinds: (Pick<Cover, 'height' | 'material' | 'hp'> & { id: string })[] } = JSON.parse(
    readFileSync(new URL('../../design2/cover.json', import.meta.url), 'utf8'),
  );
  const expected = Object.fromEntries(kinds.map(({ id, ...cover }) => [id, cover]));
  const names = Object.keys(COVER_KINDS) as CoverKind[];
  assert.equal(kinds.length, 15);
  assert.equal(new Set(kinds.map(({ id }) => id)).size, 15);
  assert.equal(names.length, 15);
  assert.deepEqual(COVER_KINDS, expected);

  for (const [index, kind] of names.entries()) {
    const shape: Shape = index % 2 === 0
      ? { kind: 'circle', x: 4, y: 5, r: 2 }
      : { kind: 'box', x: 4, y: 5, w: 2, h: 3 };
    const id = index + 1;
    const cover = makeCover(kind, shape, id);
    const wanted = { id, kind, shape, ...expected[kind] };
    assert.deepEqual(cover, wanted);
    assert.notEqual(cover.shape, shape);
    cover.shape.x += 1;
    cover.hp += 1;
    assert.deepEqual(makeCover(kind, shape, id), wanted);
    assert.equal(shape.x, 4);
  }

  assert.throws(() => makeCover('constructor' as CoverKind, { kind: 'circle', x: 4, y: 5, r: 2 }, 1),
    /Unknown cover kind constructor/);
});

test('cover: penetration follows the material table', async () => {
  const { MATERIAL_CLASS } = await import('../../src/core2/data/index.ts');
  const { penetrates } = await import('../../src/core2/cover.ts');
  const { materials }: { materials: Record<CoverMaterial, number> } = JSON.parse(
    readFileSync(new URL('../../design2/cover.json', import.meta.url), 'utf8'),
  );
  const thresholds = { wood: 1, tin: 1, ice: 1, thinwall: 2, steel: 3, sandbag: 9, stone: 9, earth: 9 };
  assert.deepEqual(materials, thresholds);
  assert.deepEqual(MATERIAL_CLASS, thresholds);

  for (const material of Object.keys(thresholds) as CoverMaterial[]) {
    for (const pen of [0, 1, 2, 3, 4]) {
      assert.equal(penetrates(material, pen), pen >= thresholds[material], `${material}, class ${pen}`);
    }
    for (const pen of [-1, 1.5, 5, 9, NaN, Infinity]) {
      assert.equal(penetrates(material, pen), false, `${material}, invalid class ${pen}`);
    }
  }
});

test('cover: a crate breaks, a stone wall does not', async () => {
  const { damageCover } = await import('../../src/core2/cover.ts');
  const kinds = ['stone_wall_low', 'crate', 'log_pile', 'crate', 'wreck'] as const;
  const world = createWorld2({
    ...SCENARIOS.range(), items: [], foes: [],
    cover: kinds.map((kind, index) => ({
      id: index + 1, kind, shape: { kind: 'box', x: 10 + index * 3, y: 20, w: 2, h: 1 },
    })),
  }, 7);
  const original = structuredClone(world);
  const placed = world.cover;
  const [, crate, , overkill] = placed;
  assert.ok(crate && overkill);
  assert.equal(crate.hp, 120);

  for (const amount of [0, -60, NaN, Infinity, -Infinity]) damageCover(world, 2, amount);
  damageCover(world, 1, 500);
  damageCover(world, 5, 500);
  damageCover(world, 100, 500);
  assert.deepEqual(world, original);

  damageCover(world, 2, 60);
  assert.equal(crate.hp, 60);
  assert.deepEqual(world.events, []);
  assert.deepEqual(placed.map(({ id }) => id), [1, 2, 3, 4, 5]);
  damageCover(world, 2, 60);
  assert.equal(crate.hp, 0);
  assert.deepEqual(placed.map(({ id }) => id), [1, 3, 4, 5]);
  assert.deepEqual(world.events, [{ type: 'cover_broken', id: 2 }]);
  damageCover(world, 2, 60);
  assert.deepEqual(world.events, [{ type: 'cover_broken', id: 2 }]);

  damageCover(world, 4, Number.MAX_VALUE);
  assert.equal(overkill.hp, 0);
  assert.equal(world.cover, placed);
  assert.deepEqual(world.cover, original.cover.filter(({ id }) => id !== 2 && id !== 4));
  assert.deepEqual(world.events, [{ type: 'cover_broken', id: 2 }, { type: 'cover_broken', id: 4 }]);
});
