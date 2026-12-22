import assert from 'node:assert/strict';
import test from 'node:test';
import { checksFor } from '../../tools/which-tests.ts';

test('plan2: which covers new folders', () => {
  const core = 'node --test test/core2/**/*.test.ts';
  const app = 'node --test test/app2/**/*.test.ts';
  assert.deepEqual(checksFor(['src/core2/aim.ts']), ['npm run check', core, 'npm run golden2']);
  assert.deepEqual(checksFor(['test/core2/ai/vision.test.ts']), ['npm run typecheck', core]);
  assert.deepEqual(checksFor(['test/golden2.test.ts']), ['npm run typecheck', 'npm run golden2']);
  for (const file of ['src/render/field2/world.ts', 'src/film/title.ts', 'src/app2/look.ts']) {
    assert.deepEqual(checksFor([file]), ['npm run check', app, 'npm run build']);
  }
  assert.deepEqual(checksFor(['test/app2/look.test.ts']), ['npm run typecheck', app]);
  assert.deepEqual(checksFor(['design2/ammo.json']), ['npm run validate2']);
  const mixed = checksFor(['src/core2/aim.ts', 'test/golden2.test.ts', 'test/core2/aim.test.ts']);
  assert.ok(!mixed.includes('npm test') && !mixed.includes('npm run test:golden'));
  assert.equal(mixed.filter(v => v === core).length, 1);
  assert.deepEqual(checksFor(['test/core.test.ts', 'test/golden.test.ts']),
    ['npm run typecheck', 'npm test', 'npm run test:golden']);
});

test('plan2: core2 change asks for golden2', () => {
  const core = 'node --test test/core2/**/*.test.ts';
  const golden = 'npm run golden2';
  assert.deepEqual(checksFor(['src/core2/aim.ts']), ['npm run check', core, golden]);
  assert.deepEqual(checksFor(['test/golden2.json']), [golden]);
  assert.deepEqual(checksFor(['test/golden2.test.ts']), ['npm run typecheck', golden]);
  assert.deepEqual(checksFor(['src/core2/ai/vision.ts', 'test/golden2.json', 'test/golden2.test.ts']),
    ['npm run check', core, golden]);
  assert.deepEqual(checksFor(['test/golden2.json.bak', 'src/core20/aim.ts']), ['npm run check']);
  assert.deepEqual(checksFor(['src/core/rng.ts', 'src/core2/aim.ts', 'test/golden2.json']),
    ['npm run check', 'npm test', 'npm run test:golden', core, golden]);
});
