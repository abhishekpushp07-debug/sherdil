import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { createWorld } from '../../src/core/sim.ts';
import { darkness } from '../../src/render/weather.ts';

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
