import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import type { CoverKind } from '../../src/core2/data/index.ts';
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
