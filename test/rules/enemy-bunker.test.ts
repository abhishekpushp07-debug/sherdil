import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { ENEMIES } from '../../src/core/data/enemies.ts';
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
