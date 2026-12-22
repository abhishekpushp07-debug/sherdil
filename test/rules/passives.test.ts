import assert from 'node:assert/strict';
import { test } from 'node:test';
import { hurtPlayer } from '../../src/core/combat.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { applyChoice } from '../../src/core/levelup.ts';
import { createWorld } from '../../src/core/sim.ts';

function fresh() {
  return createWorld(missionById(1), 7, expectedLoadout(1));
}

test('passive jacket levels match the table', () => {
  for (const [level, expected] of [[1, 92], [2, 84], [3, 76], [4, 68], [5, 60]] as const) {
    const world = fresh();
    world.p.passives.jacket = level;
    hurtPlayer(world, 100, 'bullet');
    assert.ok(Math.abs(world.stats.damageTaken - expected) < 1e-9, `jacket level ${level}`);
    assert.ok(Math.abs(world.p.hp - (100 - expected)) < 1e-9, `remaining HP at jacket level ${level}`);
  }
});

test('passive helmet levels match the table', () => {
  const world = fresh();
  for (let level = 1; level <= 5; level++) {
    applyChoice(world, { kind: 'passive', id: 'helmet', toLevel: level });
    assert.equal(world.p.passives.helmet, level);
    assert.equal(world.p.maxHp, 100 + 20 * level);
  }
});
