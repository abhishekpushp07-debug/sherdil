import assert from 'node:assert/strict';
import { test } from 'node:test';
import { DT, PLAYER, POWERS } from '../../src/core/data/arsenal.ts';
import { ENEMIES, ENEMY_KINDS } from '../../src/core/data/enemies.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { spawn, updateEnemies } from '../../src/core/foes.ts';
import { dist } from '../../src/core/geom.ts';
import { createWorld, step } from '../../src/core/sim.ts';
import { stick } from '../../src/core/stick.ts';
import type { Input, Obstacle, Vec } from '../../src/core/types.ts';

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

function walkPair(start: Vec, input: Input, rockPos: Vec, otherPos: Vec, bunker: boolean) {
  const rock: Obstacle = { kind: 'rock', pos: rockPos, r: 50 };
  const post: Obstacle = { kind: 'post', pos: otherPos, r: ENEMIES.bunker.radius };
  assert.ok(Math.abs(dist(rockPos, otherPos) - rock.r - post.r - 70) < epsilon);
  const w = arena(start, bunker ? [rock] : [rock, post]);
  if (bunker) spawn(w, 'bunker', otherPos, 0, true);
  for (let tick = 1; tick <= 90; tick++) {
    step(w, input);
    const p = w.p.pos;
    assert.ok(Math.min(p.x, p.y, w.m.size.w - p.x, w.m.size.h - p.y) >= PLAYER.r);
    assert.ok(dist(p, rockPos) >= rock.r + PLAYER.r - epsilon, 'inside rock at tick ' + tick);
    assert.ok(dist(p, otherPos) >= post.r + PLAYER.r - epsilon, 'inside post or bunker at tick ' + tick);
  }
  assert.equal(w.tick, 90);
  if (bunker) assert.equal(w.enemies[0]?.kind, 'bunker');
  return w.p.pos;
}

test('no tunneling: pairs', () => {
  for (const { input, x, y } of approaches) {
    // Rotate the gap with the heading. Hit each solid directly, then run through the middle.
    const rock = { x: centre.x - y * 85, y: centre.y + x * 85 };
    const other = { x: centre.x + y * 65, y: centre.y - x * 65 };
    for (const bunker of [false, true]) {
      for (const target of [rock, other, centre]) {
        const start = { x: target.x - 100 * x, y: target.y - 100 * y };
        const end = walkPair(start, input, rock, other, bunker);
        const advance = (end.x - target.x) * x + (end.y - target.y) * y;
        assert.ok(target === centre ? advance > 100 : advance < 0);
      }
    }
  }

  // A radius-50 rock at the layout's 70 px margin leaves only 20 px beside the wall.
  for (const { input, y } of approaches) {
    const start = { x: PLAYER.r, y: y < 0 ? 990 : 810 };
    walkPair(start, input, { x: 70, y: 900 }, { x: 70, y: 1050 }, true);
  }
});

test('no tunneling: enemies', () => {
  const rock: Obstacle = { kind: 'rock', r: 20, pos: centre };
  // Beyond the ranged units' preferred distance. One walker at a time, even for a summoning boss.
  const m = { ...missionById(1), start: { x: 1300, y: centre.y }, obstacles: [rock], placed: [], maxAlive: 1 };
  for (const kind of ENEMY_KINDS) {
    const def = ENEMIES[kind];
    if (!def.speed || def.attack.kind === 'dive') continue; // Drones fly over cover.
    const w = createWorld(m, 7, expectedLoadout(1));
    w.tick = 1; // Wave spawns can walk, unlike placed snipers and guns.
    const e = spawn(w, kind, { x: centre.x - 100, y: centre.y }, 0, false);
    const clearance = rock.r + def.radius;
    for (let tick = 0; tick < 300; tick++) {
      updateEnemies(w);
      assert.ok(dist(e.pos, centre) >= clearance - epsilon, kind + ' at tick ' + w.tick);
      assert.ok(e.pos.x < centre.x, kind + ' crossed the rock');
      w.tick++;
    }
    assert.ok(Math.abs(e.pos.x - (centre.x - clearance)) < epsilon, kind + ' reached cover');
  }
});
