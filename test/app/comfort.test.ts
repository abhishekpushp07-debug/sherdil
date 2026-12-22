import assert from 'node:assert/strict';
import { test } from 'node:test';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { createWorld } from '../../src/core/sim.ts';
import { DEFAULT_COMFORT } from '../../src/render/comfort.ts';
import { drawWorld, fxNew, PAL } from '../../src/render/draw.ts';
import { fakeCanvas } from './fake-canvas.ts';

test('comfort: defaults change nothing', () => {
  assert.deepEqual(DEFAULT_COMFORT, {
    lessShake: false, bigText: false, leftPause: false, holdSkip: 'normal', numbers: 'latin',
  });
});

test('comfort: enemy circle is dashed and fill grows', () => {
  const world = createWorld(missionById(1), 71, expectedLoadout(1));
  const fx = fxNew(false);
  const { c, marks } = fakeCanvas();
  world.blasts = [
    { side: 'them', pos: { x: 620, y: 840 }, r: 80, damage: 10, fuse: 2, total: 2, tag: 'shell' },
    { side: 'us', pos: { x: 780, y: 820 }, r: 60, damage: 10, fuse: 1, total: 2, tag: 'grenade' },
  ];
  const enemy = world.blasts[0]!;
  for (const [left, radii] of [[2, []], [1, [40]], [0, [80]]] as const) {
    enemy.fuse = left;
    marks.length = 0;
    drawWorld(c, world, fx, key => key, null, false);
    const border = marks.find(mark => mark.mode === 'stroke' && mark.colour === PAL.warn);
    assert.ok(border?.dash.length);
    const backing = marks.find(mark => mark.mode === 'stroke' && mark.colour === PAL.ink
      && mark.path.some(shape => shape.kind === 'arc' && shape.r === enemy.r));
    assert.deepEqual(backing?.dash, border.dash);
    const ownBorder = marks.find(mark => mark.mode === 'stroke' && mark.colour === PAL.ours);
    assert.deepEqual(ownBorder?.dash, []);
    const fills = marks.filter(mark => mark.mode === 'fill' && mark.colour?.startsWith('rgba(214,48,49,'))
      .flatMap(mark => mark.path.filter(shape => shape.kind === 'arc').map(shape => shape.r));
    assert.deepEqual(fills, radii);
    assert.deepEqual(c.getLineDash(), []);
  }
});
