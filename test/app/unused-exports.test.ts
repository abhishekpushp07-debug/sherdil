import assert from 'node:assert/strict';
import { test } from 'node:test';
import { findUnused } from '../../tools/unused-exports.ts';

test('unused-exports: finds an unused name', () => {
  const file = 'src/values.ts';
  const files = {
    [file]: [
      'export const used = 1, spare = 2;',
      'export type Shape = { size: number };',
      'export default 0;',
      '// export const commented = 3;',
      'const message = `export const literal = 4`;',
    ].join('\n'),
    'test/app/user.ts': 'import entry, { used as local, type Shape as Form } from "../../src/values.js";',
  };
  assert.deepEqual(findUnused(files), [{ file, name: 'spare' }]);

  assert.deepEqual(findUnused({
    ...files,
    'tools/use.ts': 'import * as all from "../src/values.ts";',
  }), []);

  const barrel = 'src/barrel.ts';
  assert.deepEqual(findUnused({
    [file]: 'export const used = 1, spare = 2; export type Shape = string;',
    [barrel]: 'export { used as alias } from "./values.ts"; export type { Shape } from "./values.ts";',
    'test/app/user.ts': 'import { alias } from "../../src/barrel"; import type { Shape } from "../../src/barrel.ts";',
  }), [{ file, name: 'spare' }]);

  assert.deepEqual(findUnused({
    [file]: 'export const used = 1; export default 2;',
    [barrel]: 'export * from "./values.ts";',
    'src/forward.ts': 'export * from "./barrel.ts";',
    'tools/use.ts': 'import { used } from "../src/forward.ts";',
  }), [{ file, name: 'default' }]);
});
