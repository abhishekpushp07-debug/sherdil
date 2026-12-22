import { readFileSync } from 'node:fs';
import { createCanvas } from '@napi-rs/canvas';
import { SAATHI_ORDER } from '../../src/core/data/arsenal.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { tr } from '../../src/core/data/strings.ts';
import { applyChoice } from '../../src/core/levelup.ts';
import { createWorld } from '../../src/core/sim.ts';
import { BAND, drawWorld, fxNew, type Ctx } from '../../src/render/draw.ts';
import assert from 'node:assert/strict';
import { test } from 'node:test';
import { newSave } from '../../src/app/save.ts';
import { uniformColors } from '../../src/app/shop.ts';

test('uniform: equipped colours use the same jungle fallback as the portrait', () => {
  const save = newSave();
  const jungle = { body: '#4F6B3A', dark: '#34482A' };
  assert.deepEqual(uniformColors(save), jungle);
  save.wearing.uniform = 'snow';
  assert.deepEqual(uniformColors(save), { body: '#DDE3E8', dark: '#9AA6B2' });
  save.wearing.uniform = 'unknown';
  assert.deepEqual(uniformColors(save), jungle);
  assert.equal(save.wearing.uniform, 'unknown');
});

test('uniform: drawn on squad and player without recolouring role bands', () => {
  const save = newSave();
  save.wearing.uniform = 'snow';
  const uniform = uniformColors(save);
  const w = createWorld(missionById(1), 5, expectedLoadout(1));
  for (const add of SAATHI_ORDER) applyChoice(w, { kind: 'saathi', add, toLevel: 1 });
  const fills: string[] = [];
  const real = createCanvas(720, 1280).getContext('2d') as unknown as Ctx;
  const canvas = new Proxy(real, {
    get(target, key) {
      const value = Reflect.get(target, key);
      return typeof value === 'function' ? value.bind(target) : value;
    },
    set(target, key, value) {
      if (key === 'fillStyle') fills.push(String(value));
      return Reflect.set(target, key, value);
    },
  });
  drawWorld(canvas, w, fxNew(false), tr(2), null, false, uniform);
  assert.ok(fills.filter(fill => fill === uniform.body).length >= 5);
  for (const kind of SAATHI_ORDER) assert.ok(fills.includes(BAND[kind]));
  assert.match(readFileSync(new URL('../../src/web/main.ts', import.meta.url), 'utf8'), /lookFor\(save\.wearing\)/);
});
