import assert from 'node:assert/strict';
import { test } from 'node:test';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { dist } from '../../src/core/geom.ts';
import { updateScript } from '../../src/core/goals.ts';
import { rnd, rngNew } from '../../src/core/rng.ts';
import { createWorld } from '../../src/core/sim.ts';
import type { Obstacle, Vec } from '../../src/core/types.ts';

const mission = missionById(1);
const { w, h } = mission.size;

function drop(start: Vec, seed: number, obstacles: Obstacle[]) {
  const world = createWorld({
    ...mission, start, obstacles, boxes: [], drops: [{ t: 0, kind: 'gussa' }],
  }, seed, expectedLoadout(1));
  updateScript(world, 0);
  const expected = rngNew(seed);
  rnd(expected);
  assert.deepEqual(world.rng, expected, 'only one random angle per drop');
  assert.equal(world.pickups.length, 1);
  const pos = world.pickups[0]!.pos;
  assert.ok(pos.x >= 40 && pos.x <= w - 40 && pos.y >= 40 && pos.y <= h - 40);
  return pos;
}

test('crate never lands in cover', () => {
  const start = { x: w / 2, y: h / 2 };
  const clear = drop(start, 7, []);
  assert.ok(Math.abs(dist(start, clear) - 190) < 1e-8);
  for (const kind of ['wire', 'ice'] as const) {
    assert.deepEqual(drop(start, 7, [{ kind, pos: clear, r: 30 }]), clear);
  }
  for (const kind of ['rock', 'sandbag', 'post', 'truck'] as const) {
    const pos = drop(start, 7, [{ kind, pos: clear, r: 30 }]);
    assert.ok(dist(pos, clear) >= 44 && dist(pos, clear) < 44.001, kind);
  }

  const offset = { x: clear.x + 40, y: clear.y };
  const shifted = drop(start, 7, [{ kind: 'rock', pos: offset, r: 30 }]);
  assert.ok(Math.abs(shifted.x - (clear.x - 4)) < 0.001 && Math.abs(shifted.y - clear.y) < 1e-8);

  // Aim into each corner. The nearest rock's rim is blocked by the other three.
  for (const [seed, dx, dy] of [[1, 1, 1], [18, 1, -1], [30, -1, 1], [9999, -1, -1]] as const) {
    const x = dx > 0 ? 40 : w - 40, y = dy > 0 ? 40 : h - 40;
    const player = { x: x + 80 * dx, y: y + 80 * dy };
    assert.deepEqual(drop(player, seed, []), { x, y });
    const obstacles: Obstacle[] = [
      { kind: 'rock', pos: { x, y }, r: 21 },
      { kind: 'sandbag', pos: { x: x + dx * 34, y }, r: 21 },
      { kind: 'post', pos: { x, y: y + dy * 34 }, r: 21 },
      { kind: 'truck', pos: { x: x + dx * 34, y: y + dy * 34 }, r: 21 },
    ];
    const pos = drop(player, seed, obstacles);
    for (const o of obstacles) assert.ok(dist(pos, o.pos) >= o.r + 14, o.kind);
    assert.ok(dist(pos, player) <= 190);
    assert.deepEqual(drop(player, seed, obstacles), pos);
  }
});
