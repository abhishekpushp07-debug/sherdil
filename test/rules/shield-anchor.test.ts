import assert from 'node:assert/strict';
import { test } from 'node:test';
import { DT } from '../../src/core/data/arsenal.ts';
import { ENEMIES } from '../../src/core/data/enemies.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { spawn, updateEnemies } from '../../src/core/foes.ts';
import { createWorld } from '../../src/core/sim.ts';

function checkContact(reverse: boolean) {
  const m = { ...missionById(10), placed: [], obstacles: [], start: { x: 500, y: 940 } };
  const w = createWorld(m, 7, expectedLoadout(10));
  const anchor = { x: 1000, y: 940 };
  const boss = spawn(w, 'boss', anchor, 0, true);
  const bunker = spawn(w, 'bunker', { x: 1130, y: 940 }, 0, true);
  const guard = spawn(w, 'sipahi', { x: 1020, y: 940 }, 0, false);
  const a = spawn(w, 'sipahi', { x: 800, y: 940 }, 0, false);
  const b = spawn(w, 'sipahi', { x: 810, y: 940 }, 0, false);

  // Exercise both sides of the separation pair.
  if (reverse) w.enemies.reverse();
  const gap = ENEMIES.boss.radius + ENEMIES.sipahi.radius;
  updateEnemies(w);
  assert.deepEqual(boss.pos, anchor);
  assert.deepEqual(guard.pos, { x: anchor.x + gap, y: anchor.y });
  // Other walkers still chase the soldier and split their overlap equally.
  const middle = 805 - ENEMIES.sipahi.speed * DT;
  assert.equal(a.pos.x, middle - ENEMIES.sipahi.radius);
  assert.equal(b.pos.x, middle + ENEMIES.sipahi.radius);

  bunker.hp = 0;
  updateEnemies(w);
  assert.ok(boss.pos.x < anchor.x - ENEMIES.boss.speed * DT, 'walking and crowd push resume together');
  assert.ok(Math.abs(guard.pos.x - boss.pos.x - gap) < 1e-9);
}

test('boss: shield anchors the commander in a crowd', () => {
  checkContact(false);
  checkContact(true);
});
