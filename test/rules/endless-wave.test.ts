import assert from 'node:assert/strict';
import { test } from 'node:test';
import { DT } from '../../src/core/data/arsenal.ts';
import { ENDLESS, expectedLoadout } from '../../src/core/data/missions.ts';
import { createWorld, step } from '../../src/core/sim.ts';

test('endless: commander arrives every five minutes', () => {
  const w = createWorld(ENDLESS, 7, expectedLoadout(ENDLESS.id));
  const arrivals: number[] = [];
  const end = Math.round(930 / DT);
  while (w.tick < end && (w.status === 'playing' || w.status === 'choosing')) {
    w.p.hp = w.p.maxHp;
    step(w, { mx: 0, my: 0, pick: w.status === 'choosing' ? 0 : -1 });
    for (const enemy of w.enemies) if (enemy.kind === 'boss') arrivals.push(w.tick);
    w.enemies = [];
  }

  assert.equal(w.tick, end);
  assert.equal(arrivals.length, 3);
  const [first, second, third] = arrivals as [number, number, number];
  assert.ok(first * DT >= 300 && first * DT <= 320, arrivals.join(', '));
  assert.equal((second - first) * DT, 300, arrivals.join(', '));
  assert.equal((third - second) * DT, 300, arrivals.join(', '));
});
