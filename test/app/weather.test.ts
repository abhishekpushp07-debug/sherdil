import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { DT } from '../../src/core/data/arsenal.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { createWorld } from '../../src/core/sim.ts';
import { darkness, streak, warnFill } from '../../src/render/weather.ts';

const draw = readFileSync(new URL('../../src/render/draw.ts', import.meta.url), 'utf8');
const fresh = (id: number) => createWorld(missionById(id), 7, expectedLoadout(id));

test('weather: darkness picks night, storm or flare', () => {
  assert.deepEqual(darkness(fresh(1)), { kind: 'clear', radius: null });
  const night = fresh(5);
  assert.deepEqual(darkness(night), { kind: 'night', radius: 250 });
  night.goal.flare = 1;
  assert.deepEqual(darkness(night), { kind: 'flare', radius: null });
  night.goal.flare = 0;
  night.p.reveal = 1;
  assert.deepEqual(darkness(night), { kind: 'flare', radius: null });
  assert.deepEqual(darkness(fresh(8)), { kind: 'storm', radius: 300 });

  const combined = fresh(18);
  assert.deepEqual(darkness(combined), { kind: 'night', radius: 280 });
  combined.goal.flare = 1;
  assert.deepEqual(darkness(combined), { kind: 'storm', radius: 280 });
  assert.match(draw, /\bdarkness\(/);
});

test('weather: snow streaks move down and right', () => {
  const speeds = [0, 1].map(i => {
    const before = streak(i, 0), after = streak(i, DT);
    const dx = after.x - before.x, dy = after.y - before.y;
    assert.ok(dx >= 6 && dx <= 11);
    assert.ok(dy >= 9 && dy <= 15);
    return { dx, dy };
  });
  assert.notDeepEqual(speeds[0], speeds[1]);

  for (let i = 0; i < 70; i++) {
    const { x, y } = streak(i, 60);
    assert.ok(x >= -90 && x < 810 && y >= -60 && y < 1340);
  }
  assert.match(draw, /\bstreak\(/);
});

test('weather: warning fill grows from zero to full', () => {
  for (const [fuse, fraction] of [[5, 0], [4, 0], [3, 0.25], [2, 0.5], [1, 0.75], [0, 1], [-1, 1]] as const) {
    assert.equal(warnFill({ fuse, total: 4 }), fraction);
  }
  assert.equal(warnFill({ fuse: 0, total: 0 }), 0);
  assert.match(draw, /\bwarnFill\(/);
});
