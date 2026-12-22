import assert from 'node:assert/strict';
import { test } from 'node:test';
import { makeRange, measureWeapon, tickRange } from '../../tools/range.ts';

test('range: dummies stay in place', () => {
  const w = makeRange();
  assert.equal(w.m.waves.length, 0);
  assert.equal(w.m.obstacles.length, 0);
  const positions = w.enemies.map(e => ({ ...e.pos }));
  assert.deepEqual(positions.map(p => Math.hypot(p.x - w.p.pos.x, p.y - w.p.pos.y)), [70, 220, 320]);

  w.p.hp = 1;
  w.p.xp = 1000;
  for (const dummy of w.enemies) {
    dummy.hp = 1;
    dummy.pos.x++;
  }
  for (let i = 0; i < 90; i++) {
    tickRange(w);
    assert.deepEqual(w.enemies.map(e => e.pos), positions);
    assert.ok(w.enemies.every(e => e.hp > 1));
  }
  assert.equal(w.tick, 90);
  assert.equal(w.status, 'playing');
  assert.equal(w.p.hp, w.p.maxHp);
  assert.equal(w.p.xp, 0);
  assert.equal(w.stats.kills, 0);
  assert.ok(w.stats.damageDealt > 0);
});

test('range: level 8 beats level 1', () => {
  const starting = measureWeapon('insas', 1);
  const upgraded = measureWeapon('insas', 8);
  assert.ok(starting > 0);
  assert.ok(upgraded > starting, `Expected ${upgraded} to exceed ${starting}`);
});

test('range: one target excludes piercing damage to other dummies', () => {
  const world = makeRange();
  world.p.weapons.insas = 8;
  const nearest = world.enemies[0]!;
  let dealt = 0;
  for (let tick = 0; tick < 60 * 30; tick++) {
    tickRange(world);
    dealt += nearest.maxHp - nearest.hp;
  }
  const single = measureWeapon('insas', 8, 'one');
  assert.equal(single, dealt / 60);
  assert.ok(Math.abs(single - 360) <= 360 * .15);
  assert.ok(measureWeapon('insas', 8) > single);
});

test('range: radial damage keeps stationary misses distinct from one spoke', () => {
  assert.throws(() => measureWeapon('insas', 1, 'rotating'), /radial/);
  for (const [level, table, fixed] of [[1, 4, 1.5], [8, 18, 18]] as const) {
    const actual = measureWeapon('lmg', level, 'one');
    const aligned = measureWeapon('lmg', level, 'rotating');
    assert.equal(actual, fixed);
    assert.ok(Math.abs(aligned - table) <= table * .15);
    if (level === 1) assert.ok(actual < aligned);
  }
});
