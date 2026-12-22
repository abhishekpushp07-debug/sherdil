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

test('top: numbers match design', () => {
  const published = design.enemies.find((enemy) => enemy.kind === 'top');
  assert.ok(published);
  const { hp, speed, radius, touch, xp, attack } = ENEMIES.top;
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

test('top: health on arrival', () => {
  const w = fresh(10);
  const base = ENEMIES.top.hp;
  for (const [tick, hp] of [
    [0, Math.round(base * w.m.scale.hp)],
    [1, base],
    [Math.round(120 / DT), Math.round(base * (1 + w.m.scale.growth * 2))],
  ] as const) {
    w.tick = tick;
    const e = spawn(w, 'top', w.p.pos, 0, false);
    assert.equal(e.hp, hp, `health at tick ${tick}`);
    assert.equal(e.maxHp, hp, `maximum health at tick ${tick}`);
  }
});

function fireGun(w: World): void {
  const gun = spawn(w, 'top', { x: w.p.pos.x + 300, y: w.p.pos.y }, 0, false);
  gun.cd = 0;
  updateEnemies(w);
}

test('top: brain one', () => {
  const w = fresh();
  fireGun(w);
  assert.deepEqual(w.blasts, [{
    side: 'them', pos: w.p.pos, r: 70, damage: 20, fuse: 1.5, total: 1.5, tag: 'shell',
  }]);
});
