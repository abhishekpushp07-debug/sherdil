import assert from 'node:assert/strict';
import test from 'node:test';
import { checkSource } from '../../tools/constitution-check.ts';

test('constitution: core2 is pure', () => {
  const path = 'src/core2/rules.ts';
  assert.deepEqual(checkSource(path, [
    'import "../core/rng.ts";',
    'import { distance } from "../core/geom.ts";',
    'import type { World } from "./types.ts";',
    'import "../core/sim.ts";',
    'const choice = Math.random();',
    'const start = new Date();',
    'const now = performance.now();',
    'fxStep(fx, events);',
  ].join('\n')), [
    { path, line: 4, rule: 'core-import' },
    { path, line: 5, rule: 'Math.random' },
    { path, line: 6, rule: 'Date' },
    { path, line: 7, rule: 'performance' },
    { path, line: 8, rule: 'core-effects' },
  ]);

  const nested = 'src/core2/ai/target.ts';
  assert.deepEqual(checkSource(nested, [
    'export type { World } from "../types.ts";',
    'import "../../core/rng.ts";',
    'import "../../core/./geom.ts";',
    'const local = import("./aim.ts");',
    'export * from "../../core/rng.ts.bak";',
    'import "../../core/data/geom.ts";',
    'import "../../core2-extra/types.ts";',
    'const old = import("../../core/sim.ts");',
    'const computed = import(name);',
    'import "node:fs";',
    'export { draw } from "../../render/draw.ts";',
  ].join('\n')), [
    ...[5, 6, 7, 8, 9, 10].map(line => ({ path: nested, line, rule: 'core-import' })),
    { path: nested, line: 11, rule: 'core-render' },
  ]);

  const legacy = 'src/core/data/table.ts';
  assert.deepEqual(checkSource(legacy, 'import "../sim.ts";\nimport "../../core2/types.ts";'), [
    { path: legacy, line: 2, rule: 'core-import' },
  ]);
  const app = 'src/app2/screens/play.ts';
  const source = 'Date.now();\ntext(c, "Start");\ntext(c, "menu.start");';
  assert.deepEqual(checkSource(app, source), [
    { path: app, line: 2, rule: 'app-words' },
    { path: app, line: 1, rule: 'Date.now' },
  ]);
  assert.deepEqual(checkSource('src/app2-extra/play.ts', source), []);
});
