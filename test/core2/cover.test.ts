import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import type { CoverKind, CoverMaterial } from '../../src/core2/data/index.ts';
import type { Cover, Shape } from '../../src/core2/types.ts';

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
