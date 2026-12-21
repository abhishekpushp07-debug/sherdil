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
