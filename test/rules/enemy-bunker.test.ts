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

test('bunker: numbers match design', () => {
  const published = design.enemies.find((enemy) => enemy.kind === 'bunker');
  assert.ok(published);
  const { hp, speed, radius, touch, xp, attack } = ENEMIES.bunker;
  assert.deepEqual({ hp, speed, radius, touch, xp, attack }, {
    hp: published.hp,
    speed: published.speed,
    radius: published.radius,
    touch: published.touch,
    xp: published.xp,
    attack: published.attack,
  });
});

test('bunker: health on arrival', () => {
  for (const id of [10, 20]) {
    const mission = missionById(id);
    const w = createWorld(mission, 7, expectedLoadout(id));
    const bunkers = w.enemies.filter(({ kind }) => kind === 'bunker');
    assert.ok(bunkers.length > 0);
    assert.equal(bunkers.length, mission.placed.filter(({ kind }) => kind === 'bunker').length);
    const hp = Math.round(ENEMIES.bunker.hp * mission.scale.hp);
    for (const bunker of bunkers) {
      assert.equal(bunker.hp, hp, `mission ${id}`);
      assert.equal(bunker.maxHp, hp, `mission ${id} maximum health`);
    }
  }
});
