import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { ENEMIES } from '../../src/core/data/enemies.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { createWorld } from '../../src/core/sim.ts';
import type { EnemyDef } from '../../src/core/types.ts';

const design = JSON.parse(readFileSync(new URL('../../design/data.json', import.meta.url), 'utf8')) as {
  enemies: EnemyDef[];
};

test('boss: numbers match design', () => {
  const published = design.enemies.find((enemy) => enemy.kind === 'boss');
  assert.ok(published);
  const { hp, speed, radius, touch, xp, attack } = ENEMIES.boss;
  assert.deepEqual({ hp, speed, radius, touch, xp, attack }, {
    hp: published.hp,
    speed: published.speed,
    radius: published.radius,
    touch: published.touch,
    xp: published.xp,
    attack: published.attack,
  });
});

test('boss: health on arrival', () => {
  for (const id of [10, 20]) {
    const mission = missionById(id);
    const w = createWorld(mission, 7, expectedLoadout(id));
    const boss = w.enemies.find(({ kind }) => kind === 'boss');
    assert.ok(boss?.fixed);
    const hp = Math.round(ENEMIES.boss.hp * mission.scale.hp);
    assert.equal(boss.hp, hp, `mission ${id}`);
    assert.equal(boss.maxHp, hp, `mission ${id} maximum health`);
  }
});
