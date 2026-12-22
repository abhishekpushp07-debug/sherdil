import assert from 'node:assert/strict';
import { test } from 'node:test';
import { createCanvas } from '@napi-rs/canvas';
import { VIEW } from '../../src/core/data/arsenal.ts';
import { loadoutFor, missionById } from '../../src/core/data/missions.ts';
import { tr } from '../../src/core/data/strings.ts';
import { createWorld } from '../../src/core/sim.ts';
import { drawWorld, fxNew, type Ctx } from '../../src/render/draw.ts';

test('draw: hud can be hidden', () => {
  const ctx = createCanvas(VIEW.w, VIEW.h).getContext('2d') as unknown as Ctx;
  const world = createWorld(missionById(1), 1, loadoutFor([], 0));
  const fx = fxNew();
  const keys: string[] = [];
  const translate = tr(2);
  const lang = (key: string) => { keys.push(key); return translate(key); };

  drawWorld(ctx, world, fx, lang);
  assert.ok(keys.includes('hud.level'));

  keys.length = 0;
  drawWorld(ctx, world, fx, lang, null, false);
  assert.ok(!keys.includes('hud.level'));
});
