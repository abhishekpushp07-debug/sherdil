import assert from 'node:assert/strict';
import { test } from 'node:test';
import { DT, PLAYER, POWERS } from '../../src/core/data/arsenal.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { dist } from '../../src/core/geom.ts';
import { createWorld, step } from '../../src/core/sim.ts';
import { stick } from '../../src/core/stick.ts';
import type { Obstacle, Vec } from '../../src/core/types.ts';

const centre = { x: 700, y: 900 };
const epsilon = 1e-8;
const approaches = Array.from({ length: 16 }, (_, i) => {
  // Line up with the actual replay stick so rounding cannot turn a direct hit into a glancing one.
  const angle = i * Math.PI / 8;
  const { mx, my } = stick(Math.cos(angle), Math.sin(angle));
  const length = Math.sqrt(mx * mx + my * my);
  return { input: { mx, my, pick: -1 }, x: mx / length, y: my / length, strength: Math.min(1, length) };
});

function arena(start: Vec, obstacles: Obstacle[]) {
  const m = { ...missionById(1), start, obstacles, boxes: [], waves: [], placed: [], drops: [] };
  const w = createWorld(m, 7, expectedLoadout(1));
  w.p.tiranga = POWERS.tiranga.seconds;
  return w;
}

test('no tunneling: soldier', () => {
  const bag: Obstacle = { kind: 'sandbag', pos: centre, r: 20 };
  const ice: Obstacle = { kind: 'ice', pos: centre, r: 120 };
  for (const { input, x, y, strength } of approaches) {
    for (const slide of [false, true]) {
      const start = { x: centre.x - 100 * x, y: centre.y - 100 * y };
      const w = arena(start, slide ? [bag, ice] : [bag]);
      for (let tick = 1; tick <= 90; tick++) {
        step(w, input);
        const pos = w.p.pos;
        if (tick === 1) {
          const speed = PLAYER.speed * POWERS.tiranga.speed * (slide ? 1.35 : 1);
          assert.ok(Math.abs(dist(start, pos) - speed * strength * DT) < epsilon);
        }
        assert.ok(dist(pos, centre) >= bag.r + PLAYER.r - epsilon);
        assert.ok((pos.x - centre.x) * x + (pos.y - centre.y) * y < 0, 'crossed the sandbag');
      }
      assert.equal(w.tick, 90);
      assert.ok(Math.abs(dist(w.p.pos, centre) - bag.r - PLAYER.r) < epsilon, 'reached cover');
    }
  }
});
