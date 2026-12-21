import assert from 'node:assert/strict';
import test from 'node:test';
import { checkSource } from '../../tools/constitution-check.ts';

const app = 'src/app/sample.ts';

test('constitution: flags any type', () => {
  const text = [
    'const target: any = data;',
    'const result = target as any;',
    'type Pairs = Map<string, Array<any>>;',
    'const any = choices.some(valid);',
  ].join('\n');
  assert.deepEqual(checkSource(app, text), [1, 2, 3].map(line => ({ path: app, line, rule: 'any' })));
});

test('constitution: ignores comments and strings', () => {
  const text = [
    '// const skipped: any = 3;',
    '/* two lines',
    '   of text as any */',
    'const url = "https://host/a: any";',
    "const quote = 'don\\'t flag: any';",
    'const sample = `as any and \\${outside as any}',
    '  ${format({ label: "as any", text: `${value as any}` })} raw: any`;',
    'const next = "https://host" as /* allowed comment */ any;',
  ].join('\r\n');
  assert.deepEqual(checkSource(app, text), [7, 8].map(line => ({ path: app, line, rule: 'any' })));
});

test('constitution: flags class and enum', () => {
  const text = [
    'export class Pilot {}',
    'export default abstract class Field {}',
    'declare class Vehicle {}',
    'enum Kind { One }',
    'export const enum Heading { North }',
    'declare enum Level { Low }',
    'const labels = { className: 1, enumValue: 2, class: "name", enum: "type" };',
    'const item = sample.className + sample.enumValue;',
    'class A {} export enum B {}',
  ].join('\n');
  assert.deepEqual(checkSource(app, text), [
    ...[1, 2, 3].map(line => ({ path: app, line, rule: 'class' })),
    ...[4, 5, 6].map(line => ({ path: app, line, rule: 'enum' })),
    { path: app, line: 9, rule: 'class' },
    { path: app, line: 9, rule: 'enum' },
  ]);
});

const core = 'src/core/rng.ts';

test('constitution: core has no random or Date', () => {
  const text = [
    '// Seeded random numbers (mulberry32). The core never calls Math.random or Date.',
    'const update = validate(lastDate); const value = Math.randomize();',
    'const roll = Math /* seeded? */ .random();',
    'const now = new Date(Date.now());',
    'const label = `Date ${Math.random()}`;',
    'const clock = Date.now(); const choose = Math.random;',
  ].join('\n');
  assert.deepEqual(checkSource(core, text), [
    { path: core, line: 3, rule: 'Math.random' },
    { path: core, line: 4, rule: 'Date' },
    { path: core, line: 5, rule: 'Math.random' },
    { path: core, line: 6, rule: 'Date' },
    { path: core, line: 6, rule: 'Math.random' },
  ]);
  assert.deepEqual(checkSource('src/web/main.ts', text), []);
  assert.deepEqual(checkSource('src/core-extra/main.ts', text), []);
});
