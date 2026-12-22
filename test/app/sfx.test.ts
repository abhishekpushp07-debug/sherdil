import assert from 'node:assert/strict';
import { test } from 'node:test';
import design from '../../design/sfx.json' with { type: 'json' };
import { playRecipe, RECIPES, SFX_NAMES } from '../../src/audio/sfx.ts';
import { fakeAudio } from './fake-audio.ts';

test('sfx: table has forty recipes', () => {
  assert.equal(SFX_NAMES.length, 40);
  assert.equal(new Set(SFX_NAMES).size, 40);
  assert.deepEqual(SFX_NAMES, design.map(({ name }) => name));
  assert.deepEqual(Object.keys(RECIPES), [...SFX_NAMES]);
  assert.deepEqual(SFX_NAMES.map(name => RECIPES[name]), design);
});

test('sfx: a tone uses the table pitches', () => {
  const { context, gains, oscillators, destination } = fakeAudio();
  const recipe = RECIPES.fire;
  assert.equal(playRecipe(context, recipe, 0.5), true);
  assert.equal(oscillators.length, 1);
  assert.equal(gains.length, 1);
  const [oscillator] = oscillators;
  const [gain] = gains;
  assert.ok(oscillator && gain);

  const start = context.currentTime, end = start + recipe.secs;
  assert.equal(oscillator.type, recipe.wave);
  assert.deepEqual(oscillator.frequency.calls, [
    { kind: 'set', value: recipe.from, at: start },
    { kind: 'ramp', value: recipe.to, at: end },
  ]);
  assert.deepEqual(oscillator.starts, [start]);
  assert.deepEqual(oscillator.stops, [end]);
  assert.deepEqual(gain.gain.calls, [
    { kind: 'set', value: 0.0001, at: start },
    { kind: 'ramp', value: recipe.gain * 0.5, at: start + 0.004 },
    { kind: 'ramp', value: 0.0001, at: end },
  ]);
  assert.equal(oscillator.outputs[0], gain);
  assert.equal(gain.outputs[0], destination);

  oscillator.onended?.();
  assert.deepEqual(oscillator.outputs, []);
  assert.deepEqual(gain.outputs, []);
});
