import assert from 'node:assert/strict';
import { test } from 'node:test';
import design from '../../design/sfx.json' with { type: 'json' };
import { allow, loudness, play, playRecipe, RECIPES, setHidden, setSoundOn, setVolume, SFX_NAMES, sfxNew, uiSound, unlock, type PlayTimes } from '../../src/audio/sfx.ts';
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

test('sfx: noise goes through a lowpass filter', () => {
  const { context, buffers, filters, gains, oscillators, players } = fakeAudio();
  const recipe = RECIPES.boom;
  playRecipe(context, recipe);
  playRecipe(context, recipe);
  playRecipe(context, RECIPES.wind);
  assert.deepEqual(oscillators, []);
  assert.equal(buffers.length, 2);
  assert.equal(filters.length, 3);
  assert.equal(players[0]?.buffer, buffers[0]);
  assert.equal(players[1]?.buffer, buffers[0]);
  assert.equal(players[2]?.buffer, buffers[1]);
  assert.equal(buffers[0]?.length, Math.ceil(context.sampleRate * recipe.secs));
  assert.ok(buffers[0]?.getChannelData(0).some(value => value < 0));
  assert.ok(buffers[0]?.getChannelData(0).some(value => value > 0));
  assert.equal(filters[0]?.type, 'lowpass');
  assert.deepEqual(filters[0]?.frequency.calls, [
    { kind: 'set', value: recipe.from, at: context.currentTime },
    { kind: 'ramp', value: recipe.to, at: context.currentTime + recipe.secs },
  ]);
  assert.equal(players[0]?.outputs[0], filters[0]);
  assert.equal(filters[0]?.outputs[0], gains[0]);
  assert.deepEqual(players[0]?.stops, [context.currentTime + recipe.secs]);

  const other = fakeAudio();
  playRecipe(other.context, recipe);
  assert.equal(other.buffers.length, 1);
  assert.notEqual(other.buffers[0], buffers[0]);
});

test('sfx: no context and unknown name stay silent', () => {
  const { context, oscillators } = fakeAudio();
  let factories = 0;
  const state = sfxNew(() => { factories++; return context; });
  assert.equal(play(state, '__proto__', 0), false);
  assert.equal(play(state, 'not-a-recipe', 0), false);
  assert.equal(factories, 0);
  assert.equal(oscillators.length, 0);
  assert.equal(play(state, 'tap', 0), true);
  assert.equal(factories, 1);
  assert.equal(oscillators.length, 1);

  assert.equal(play(sfxNew(() => null), 'fire', 0), false);
  let unavailable = 0;
  const absent = sfxNew(() => { unavailable++; throw new Error('Audio unavailable'); });
  assert.equal(play(absent, 'fire', 0), false);
  assert.equal(play(absent, 'boom', 0), false);
  assert.equal(unavailable, 1);

  const broken = sfxNew(() => ({ ...context, createGain() { throw new Error('Audio unavailable'); } }));
  assert.equal(play(broken, 'fire', 0), false);
  assert.deepEqual(oscillators.at(-1)?.starts, []);
});

test('sfx: throttle stops a sound over its limit', () => {
  const input: PlayTimes = Object.freeze({ locked: Object.freeze([0, 100, 200, 300]) });
  const refused = allow(input, 'locked', 999);
  assert.equal(refused.allowed, false);
  assert.deepEqual(refused.times, input);
  assert.equal(allow(refused.times, 'tap', 999).allowed, true);

  const accepted = allow(refused.times, 'locked', 1000);
  assert.equal(accepted.allowed, true);
  assert.deepEqual(accepted.times.locked, [100, 200, 300, 1000]);
  assert.deepEqual(input.locked, [0, 100, 200, 300]);
  assert.equal(allow(accepted.times, 'locked', NaN).allowed, false);
  assert.equal(allow(accepted.times, 'locked', 400).allowed, false);
});

test('sfx: play drops the fifteenth shot in one second', () => {
  const { context, gains, oscillators } = fakeAudio();
  const state = sfxNew(() => context);
  for (let i = 0; i < 14; i++) assert.equal(play(state, 'fire', i * 60), true);
  assert.equal(play(state, 'fire', 840), false);
  assert.equal(oscillators.length, 14);
  assert.equal(gains.length, 14);
  assert.equal(play(state, 'fire', 1000), true);
  assert.equal(oscillators.length, 15);
});

test('sfx: loudness falls after 500 px', () => {
  assert.deepEqual([0, 500, 850, 1200, 2000].map(loudness), [1, 1, 0.625, 0.25, 0.25]);
});

test('sfx: a far blast has lower gain', () => {
  const { context, gains } = fakeAudio();
  const state = sfxNew(() => context);
  const listener = { x: 0, y: 0 };
  assert.equal(play(state, 'boom', 0, { x: 300, y: 400 }, listener), true);
  assert.equal(play(state, 'boom', 0, { x: 720, y: 960 }, listener), true);
  assert.equal(play(state, 'boom', 0, { x: 720, y: 960 }), true);
  assert.equal(play(state, 'tap', 0), true);
  assert.deepEqual(gains.map(gain => gain.gain.calls[1]?.value), [
    RECIPES.boom.gain, RECIPES.boom.gain * 0.25, RECIPES.boom.gain, RECIPES.tap.gain,
  ]);
});

test('sfx: zero volume makes no nodes', () => {
  const { context, oscillators, gains, buffers, players } = fakeAudio();
  let factories = 0;
  const state = sfxNew(() => { factories++; return context; });
  setVolume(state, 'master', -1);
  assert.equal(state.master, 0);
  assert.equal(play(state, 'boom', 0), false);
  setVolume(state, 'master', 2);
  assert.equal(state.master, 1);
  setVolume(state, 'sfx', 0);
  assert.equal(play(state, 'tap', 0), false);
  assert.equal(factories, 0);
  assert.deepEqual([oscillators.length, gains.length, buffers.length, players.length], [0, 0, 0, 0]);

  setVolume(state, 'master', 0.5);
  setVolume(state, 'sfx', 0.25);
  assert.equal(play(state, 'tap', 0), true);
  assert.equal(gains[0]?.gain.calls[1]?.value, RECIPES.tap.gain * 0.125);
  setVolume(state, 'sfx', NaN);
  assert.equal(play(state, 'boom', 0), false);
  assert.deepEqual([oscillators.length, gains.length, buffers.length, players.length], [1, 1, 0, 0]);
});

test('sfx: the sound switch mutes and unmutes', () => {
  const { context, gains, oscillators, players } = fakeAudio();
  let factories = 0;
  const state = sfxNew(() => { factories++; return context; });
  setSoundOn(state, false);
  assert.equal(state.sfx, 0);
  assert.equal(play(state, 'fire', 0), false);
  assert.equal(play(state, 'boom', 0), false);
  assert.deepEqual([factories, gains.length, oscillators.length, players.length], [0, 0, 0, 0]);

  setSoundOn(state, true);
  assert.equal(state.sfx, 1);
  assert.equal(play(state, 'fire', 0), true);
  assert.equal(play(state, 'boom', 0), true);
  setSoundOn(state, false);
  assert.equal(play(state, 'tap', 100), false);
  assert.deepEqual([factories, gains.length, oscillators.length, players.length], [1, 2, 1, 1]);
});

test('sfx: unlock resumes a sleeping context once', async () => {
  const { context, lifecycle, oscillators } = fakeAudio(4, 'suspended');
  let factories = 0;
  const state = sfxNew(() => { factories++; return context; });
  const first = unlock(state);
  const second = unlock(state);
  assert.equal(factories, 1);
  assert.equal(lifecycle.resumes, 1);
  await Promise.all([first, second]);
  assert.equal(context.state, 'running');
  await unlock(state);
  assert.equal(lifecycle.resumes, 1);
  assert.equal(oscillators.length, 0);
  assert.equal(play(state, 'tap', 0), true);

  const alreadyRunning = fakeAudio();
  await unlock(sfxNew(() => alreadyRunning.context));
  assert.equal(alreadyRunning.lifecycle.resumes, 0);
  await unlock(sfxNew(() => null));
});

test('sfx: hidden suspends and visible resumes', async () => {
  const { context, lifecycle, oscillators } = fakeAudio();
  let factories = 0;
  const state = sfxNew(() => { factories++; return context; });
  await setHidden(state, true);
  assert.equal(play(state, 'fire', 0), false);
  await setHidden(state, false);
  assert.equal(factories, 0);

  assert.equal(play(state, 'tap', 0), true);
  await setHidden(state, true);
  await setHidden(state, false);
  assert.equal(context.state, 'suspended');
  assert.equal(lifecycle.resumes, 0);
  assert.equal(play(state, 'fire', 100), false);
  assert.equal(oscillators.length, 1);

  await unlock(state);
  const hidden = setHidden(state, true);
  const stillHidden = setHidden(state, true);
  assert.equal(play(state, 'fire', 200), false);
  const visible = setHidden(state, false);
  await Promise.all([hidden, stillHidden, visible]);
  assert.equal(factories, 1);
  assert.deepEqual(lifecycle, { resumes: 2, suspends: 2 });
  assert.equal(context.state, 'running');
  assert.equal(play(state, 'fire', 200), true);
});

test('sfx: ui sounds use known names', async () => {
  const { readFileSync } = await import('node:fs');
  const main = readFileSync('src/web/main.ts', 'utf8');
  const { context } = fakeAudio();
  const heard: string[] = [];
  const state = sfxNew(() => context, (name, volume, step) => {
    assert.ok(volume > 0);
    heard.push(name + (step ?? ''));
    return true;
  });
  for (const kind of ['tap', 'locked', 'star', 'coin', 'buy', 'medal'] as const) {
    assert.ok(uiSound(state, kind, kind === 'star' ? 2 : undefined));
    assert.ok(SFX_NAMES.includes(kind));
  }
  assert.deepEqual(heard, ['tap', 'locked', 'star2', 'coin', 'buy', 'medal']);
  for (const kind of ['tap', 'locked', 'star', 'coin']) assert.ok(main.includes(`uiSound(liveSfx, '${kind}'`));
});
