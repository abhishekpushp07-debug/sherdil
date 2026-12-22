import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { DT } from '../../src/core/data/arsenal.ts';
import { ENEMIES } from '../../src/core/data/enemies.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { spawn, updateEnemies } from '../../src/core/foes.ts';
import { createWorld } from '../../src/core/sim.ts';
import type { EnemyDef, World } from '../../src/core/types.ts';

const design = JSON.parse(readFileSync(new URL('../../design/data.json', import.meta.url), 'utf8')) as {
  enemies: EnemyDef[];
};

test('drone: numbers match design', () => {
  const published = design.enemies.find((enemy) => enemy.kind === 'drone');
  assert.ok(published);
  const { hp, speed, radius, touch, xp, attack } = ENEMIES.drone;
  assert.deepEqual({ hp, speed, radius, touch, xp, attack }, {
    hp: published.hp,
    speed: published.speed,
    radius: published.radius,
    touch: published.touch,
    xp: published.xp,
    attack: published.attack,
  });
});

function fresh(id = 1) {
  const mission = missionById(id);
  return createWorld({ ...mission, boxes: [], obstacles: [], placed: [], waves: [] }, 7, expectedLoadout(id));
}

test('drone: health on arrival', () => {
  const w = fresh(10);
  const base = ENEMIES.drone.hp;
  for (const [tick, hp] of [
    [0, Math.round(base * w.m.scale.hp)],
    [1, base],
    [Math.round(120 / DT), Math.round(base * (1 + w.m.scale.growth * 2))],
  ] as const) {
    w.tick = tick;
    const e = spawn(w, 'drone', w.p.pos, 0, false);
    assert.equal(e.hp, hp, `health at tick ${tick}`);
    assert.equal(e.maxHp, hp, `maximum health at tick ${tick}`);
  }
});

function stepsIn(seconds: number): number {
  return Math.round(seconds / DT);
}

test('drone: brain one', () => {
  const w = fresh();
  const start = { x: w.p.pos.x + 300, y: w.p.pos.y };
  const rock = { kind: 'rock', pos: { x: start.x - 70, y: start.y }, r: 30 } as const;
  w.m = { ...w.m, obstacles: [rock] };
  const drone = spawn(w, 'drone', start, 0, false);

  for (let i = 0; i < stepsIn(1); i++) {
    updateEnemies(w);
    assert.equal(drone.pos.y, start.y);
  }
  assert.ok(drone.pos.x < rock.pos.x - rock.r);
  assert.ok(Math.abs(start.x - drone.pos.x - ENEMIES.drone.speed) < 1e-8);
});
