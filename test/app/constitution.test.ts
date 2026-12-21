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
