import assert from 'node:assert/strict';
import { test } from 'node:test';
import shop from '../../design/shop.json' with { type: 'json' };
import { DEFAULT_LOOK, gunColour, lookFor, uniformColours } from '../../src/render/look.ts';
import { PAL } from '../../src/render/paint.ts';

test('look: default is jungle, steel and standard', () => {
  assert.deepEqual(DEFAULT_LOOK, {
    body: '#4F6B3A', dark: '#34482A', gun: '#22262B', helmet: 'standard', patch: false,
  });
  assert.equal(DEFAULT_LOOK.body.toLowerCase(), PAL.olive);
  assert.equal(DEFAULT_LOOK.dark.toLowerCase(), PAL.oliveDark);
  assert.equal(DEFAULT_LOOK.gun.toLowerCase(), PAL.gun);
});

test('look: twelve uniforms with valid colours', () => {
  assert.equal(shop.uniforms.length, 12);
  for (const row of shop.uniforms) {
    const actual = uniformColours(row.id);
    assert.match(actual.body, /^#[0-9a-f]{6}$/i);
    assert.match(actual.dark, /^#[0-9a-f]{6}$/i);
    assert.deepEqual(actual, { body: `#${row.body}`, dark: `#${row.dark}`, patch: row.id === 'patch' });
  }
});

test('look: eight gun colours', () => {
  assert.equal(shop.guns.length, 8);
  for (const row of shop.guns) {
    assert.match(gunColour(row.id), /^#[0-9a-f]{6}$/i);
    assert.equal(gunColour(row.id), `#${row.colour}`);
  }
  assert.equal(gunColour('missing'), DEFAULT_LOOK.gun);
});

test('look: unknown ids fall back to default', () => {
  const wearing = { uniform: 'patch', gun: 'snow', helmet: 'net' };
  assert.deepEqual(lookFor(wearing), { ...DEFAULT_LOOK, gun: '#CCD4DB', helmet: 'net', patch: true });
  assert.deepEqual(lookFor({ uniform: 'snow', gun: 'unknown', helmet: 'gold' }), {
    body: '#DDE3E8', dark: '#9AA6B2', gun: DEFAULT_LOOK.gun, helmet: 'gold', patch: false,
  });
  assert.deepEqual(lookFor({ uniform: 'bad', gun: 'bad', helmet: 'bad' }), DEFAULT_LOOK);
});
