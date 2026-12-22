import assert from 'node:assert/strict';
import { test } from 'node:test';
import medals from '../../design/medals.json' with { type: 'json' };
import { STRINGS } from '../../src/core/data/strings.ts';


test('medals screen: all medal words are localized', () => {
  assert.equal(Object.keys(STRINGS).filter(key => key.startsWith('medal.name.')).length, 46);
  assert.equal(Object.keys(STRINGS).filter(key => key.startsWith('medal.how.')).length, 46);
  for (const { id, name } of medals) {
    assert.equal(STRINGS[`medal.name.${id}`]?.[0], name, id);
    for (const part of ['name', 'how']) {
      const row = STRINGS[`medal.${part}.${id}`];
      assert.ok(row, id);
      assert.ok(row.every(value => value.trim().length > 0), id);
      assert.match(row[1], /\p{Script=Devanagari}/u, id);
    }
  }
});
