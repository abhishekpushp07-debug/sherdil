import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { DT } from '../../src/core/data/arsenal.ts';
import { ENEMIES } from '../../src/core/data/enemies.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { spawn, updateEnemies } from '../../src/core/foes.ts';
import { dist } from '../../src/core/geom.ts';
import { createWorld } from '../../src/core/sim.ts';
import type { EnemyDef } from '../../src/core/types.ts';

const design = JSON.parse(readFileSync(new URL('../../design/data.json', import.meta.url), 'utf8')) as {
  enemies: EnemyDef[];
};

test('bhaari: numbers match design', () => {
  const published = design.enemies.find((enemy) => enemy.kind === 'bhaari');
  assert.ok(published);
  const { hp, speed, radius, touch, xp, attack } = ENEMIES.bhaari;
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

test('bhaari: health on arrival', () => {
  const w = fresh(10);
  const base = ENEMIES.bhaari.hp;
  for (const [tick, hp] of [
    [0, Math.round(base * w.m.scale.hp)],
    [1, base],
    [Math.round(120 / DT), Math.round(base * (1 + w.m.scale.growth * 2))],
  ] as const) {
    w.tick = tick;
    const e = spawn(w, 'bhaari', w.p.pos, 0, false);
    assert.equal(e.hp, hp, `health at tick ${tick}`);
    assert.equal(e.maxHp, hp, `maximum health at tick ${tick}`);
  }
});

test('bhaari: brain one', () => {
  const w = fresh();
  const start = { x: w.p.pos.x + 400, y: w.p.pos.y };
  const e = spawn(w, 'bhaari', start, 0, false);
  for (let i = 0; i < 1 / DT; i++) updateEnemies(w);

  assert.ok(Math.abs(dist(e.pos, w.p.pos) - (400 - ENEMIES.bhaari.speed)) < 1e-8);
  assert.equal(e.pos.y, start.y);
});

test('bhaari: brain two', () => {
  const w = fresh();
  spawn(w, 'bhaari', w.p.pos, 0, false);
  const hits: number[] = [];
  for (let tick = 1; tick <= 3 / DT; tick++) {
    const previousHp = w.p.hp;
    updateEnemies(w);
    if (w.p.hp < previousHp) hits.push(tick);
  }

  assert.equal(hits.length, 5);
  assert.equal(hits[0], 1);
  assert.ok(hits.slice(1).every((tick, i) => (tick - hits[i]!) * DT >= 0.6), hits.join(', '));
  assert.equal(w.stats.hurtBy.touch, 5 * ENEMIES.bhaari.touch * w.m.scale.dmg);
});
