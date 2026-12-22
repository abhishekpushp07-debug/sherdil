import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { SFX } from '../../src/web/audio.ts';

function assertRecipes(names: readonly string[]): void {
  const design = JSON.parse(readFileSync(new URL('../../design/sfx.json', import.meta.url), 'utf8')) as Array<{
    name: string;
    wave: OscillatorType;
    from: number;
    to: number;
    secs: number;
    gain: number;
  }>;

  for (const name of names) {
    const recipe = design.find(row => row.name === name);
    assert.ok(recipe, `${name} has a design recipe`);
    const { wave, from, to, secs, gain } = recipe;
    assert.deepEqual(SFX[name], { wave, from, to, secs, gain }, name);
  }
}

test('audio: recipes match design', () => { assertRecipes(['locked', 'tap']); });
test('audio: card sounds match design', () => { assertRecipes(['card', 'levelup']); });
