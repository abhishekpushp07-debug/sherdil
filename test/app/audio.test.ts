import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { SFX } from '../../src/web/audio.ts';

test('audio: recipes match design', () => {
  const design = JSON.parse(readFileSync(new URL('../../design/sfx.json', import.meta.url), 'utf8')) as Array<{
    name: string;
    wave: OscillatorType;
    from: number;
    to: number;
    secs: number;
    gain: number;
  }>;

  for (const name of ['locked', 'tap']) {
    const recipe = design.find(row => row.name === name);
    assert.ok(recipe, `${name} has a design recipe`);
    const { wave, from, to, secs, gain } = recipe;
    assert.deepEqual(SFX[name], { wave, from, to, secs, gain }, name);
  }
});
