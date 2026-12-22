import assert from 'node:assert/strict';
import { test } from 'node:test';
import { createCanvas } from '@napi-rs/canvas';
import { VIEW } from '../../src/core/data/arsenal.ts';
import { loadoutFor, missionById } from '../../src/core/data/missions.ts';
import { tr } from '../../src/core/data/strings.ts';
import { createWorld } from '../../src/core/sim.ts';
import { drawSoldier, drawWorld, fxNew, PAL, type Ctx } from '../../src/render/draw.ts';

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

test('draw: soldier colours', () => {
  const ctx = createCanvas(80, 80).getContext('2d') as unknown as Ctx;
  const fills: string[] = [];
  ctx.fill = () => { fills.push(String(ctx.fillStyle)); };

  drawSoldier(ctx, 40, 40, 0, null, false);
  assert.deepEqual(fills.slice(1), [PAL.oliveDark, PAL.olive, PAL.oliveDark, PAL.olive]);

  const look = { body: '#dde3e8', dark: '#9aa6b2' };
  fills.length = 0;
  drawSoldier(ctx, 40, 40, 0, null, false, look);
  assert.deepEqual(fills.slice(1), [look.dark, look.body, look.dark, look.body]);
});
