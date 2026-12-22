import assert from 'node:assert/strict';
import { test } from 'node:test';
import { createCanvas } from '@napi-rs/canvas';
import { missionById, expectedLoadout } from '../../src/core/data/missions.ts';
import { createWorld } from '../../src/core/sim.ts';
import { drawWorld, fxNew, type Ctx } from '../../src/render/draw.ts';
import { arrowList } from '../../src/render/hud-edge.ts';
import { camera } from '../../src/render/navigation.ts';

test('summit: keep the approach visible below the header without drawing a power pickup on the finish line', () => {
  const ctx = createCanvas(720, 1280).getContext('2d');
  for (const id of [9, 19]) {
    const w = createWorld(missionById(id), 1999, expectedLoadout(id));
    const goal = w.m.objective;
    assert.equal(goal.kind, 'climb');
    w.m = { ...w.m, obstacles: [] };
    w.enemies = [];
    w.pickups = [];
    w.p.pos.x = w.m.size.w / 2;
    const summit = () => arrowList(w).filter(a => a.kind === 'goal' && a.symbol === 'summit');
    for (const y of [-10, 0, 90, 170, 200]) {
      w.p.pos.y = goal.summitY + 704 - y;
      assert.equal(goal.summitY - camera(w).y, y);
      const cues = summit();
      assert.equal(cues.length, 1);
      assert.ok(cues[0]!.y >= 202 && cues[0]!.angle === -Math.PI / 2);
    }
    w.p.pos.y = goal.summitY + 450;
    assert.equal(summit().length, 0);
    const y = goal.summitY - camera(w).y;
    drawWorld(ctx as unknown as Ctx, w, fxNew(false), key => key, null, false);
    const pixels = ctx.getImageData(319, y - 70, 80, 75).data;
    let green = 0;
    for (let i = 0; i < pixels.length; i += 4) {
      const r = pixels[i]!, g = pixels[i + 1]!, b = pixels[i + 2]!;
      assert.ok(!(r === 255 && g === 153 && b === 51), 'no false Tiranga pickup');
      if (g > r + 50 && g > b + 30) green++;
    }
    assert.ok(green > 200, 'the route boundary remains visible');
  }
});
